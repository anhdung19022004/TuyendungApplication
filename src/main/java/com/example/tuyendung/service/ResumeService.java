package com.example.tuyendung.service;

import com.example.tuyendung.entity.ApplicationStatus;
import com.example.tuyendung.entity.Resume;
import com.example.tuyendung.repository.ApplicationRepository;
import com.example.tuyendung.repository.ResumeRepository;
import com.example.tuyendung.repository.UserRepository;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ResumeService {

    private final ResumeRepository resumes;
    private final ApplicationRepository applications;
    private final UserRepository users;
    private final Path directory;

    public ResumeService(ResumeRepository resumes, ApplicationRepository applications, UserRepository users,
                         @Value("${app.upload-dir}") String uploadDir) {
        this.resumes = resumes;
        this.applications = applications;
        this.users = users;
        this.directory = Path.of(uploadDir, "resume").toAbsolutePath();
    }

    public record Download(String fileName, Resource resource) {
    }

    public List<Resume> findByCandidate(String email) {
        return resumes.findByCandidateEmailOrderByIdDesc(email);
    }

    /** Trả về thông báo lỗi, hoặc null nếu tải lên thành công. */
    public String upload(String email, MultipartFile file) {
        if (file.isEmpty()) {
            return "Bạn chưa chọn file";
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        try {
            if (!matchesContent(file, extension)) {
                return "CV phải là file PDF, DOC, DOCX, JPG hoặc PNG";
            }
            if (original.length() > 200) {
                return "Tên file quá dài";
            }
            Files.createDirectories(directory);
            String storedName = UUID.randomUUID() + "." + extension;
            file.transferTo(directory.resolve(storedName));
            Resume resume = new Resume();
            resume.setCandidate(users.findByEmail(email).orElseThrow());
            resume.setFileName(original);
            resume.setStoragePath(storedName);
            resumes.save(resume);
            return null;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Nội dung file phải đúng với đuôi file, không tin riêng tên file. */
    private static boolean matchesContent(MultipartFile file, String extension) throws IOException {
        try (InputStream in = file.getInputStream()) {
            return switch (extension) {
                case "pdf" -> startsWith(in, '%', 'P', 'D', 'F', '-');
                case "doc" -> startsWith(in, 0xD0, 0xCF, 0x11, 0xE0);
                case "jpg", "jpeg" -> startsWith(in, 0xFF, 0xD8, 0xFF);
                case "png" -> startsWith(in, 0x89, 'P', 'N', 'G');
                // DOCX là file zip có chứa phần văn bản của Word
                case "docx" -> containsEntry(new ZipInputStream(in), "word/document.xml");
                default -> false;
            };
        }
    }

    private static boolean startsWith(InputStream in, int... signature) throws IOException {
        for (int expected : signature) {
            if (in.read() != expected) {
                return false;
            }
        }
        return true;
    }

    private static boolean containsEntry(ZipInputStream zip, String name) throws IOException {
        for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
            if (entry.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    public Download download(Long id, String email) {
        boolean allowed = resumes.findByIdAndCandidateEmail(id, email).isPresent()
                || applications.existsByResumeIdAndJobCompanyOwnerEmailAndStatusNot(
                        id, email, ApplicationStatus.WITHDRAWN);
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Resume resume = resumes.findById(id).orElseThrow();
        Resource resource = new FileSystemResource(directory.resolve(resume.getStoragePath()));
        if (!resource.exists()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return new Download(resume.getFileName(), resource);
    }
}

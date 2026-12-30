package com.example.tuyendung.service;

import com.example.tuyendung.entity.ApplicationStatus;
import com.example.tuyendung.entity.Role;
import com.example.tuyendung.entity.User;
import com.example.tuyendung.repository.ApplicationRepository;
import com.example.tuyendung.repository.UserRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AvatarService {

    private final UserRepository users;
    private final ApplicationRepository applications;
    private final Path directory;

    public AvatarService(UserRepository users, ApplicationRepository applications,
                         @Value("${app.upload-dir}") String uploadDir) {
        this.users = users;
        this.applications = applications;
        this.directory = Path.of(uploadDir, "avatar").toAbsolutePath();
    }

    /** Trả về false nếu file không phải ảnh JPG hoặc PNG. */
    public boolean upload(String email, MultipartFile file) {
        String extension = file.isEmpty() ? null : CompanyImageService.extensionOf(file);
        if (extension == null) {
            return false;
        }
        User user = users.findByEmail(email).orElseThrow();
        String old = user.getAvatarFile();
        String name = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(directory);
            file.transferTo(directory.resolve(name));
            user.setAvatarFile(name);
            users.save(user);
            if (old != null) {
                Files.deleteIfExists(directory.resolve(old));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return true;
    }

    /**
     * Logo công ty ai cũng xem được. Ảnh ứng viên chỉ chính họ và công ty đã nhận đơn xem được.
     * viewerEmail là null khi chưa đăng nhập.
     */
    public Resource load(Long userId, String viewerEmail) {
        User user = users.findById(userId).orElseThrow(AvatarService::notFound);
        boolean allowed = user.getRole() == Role.EMPLOYER
                || user.getEmail().equals(viewerEmail)
                || (viewerEmail != null && applications.existsByCandidateIdAndJobCompanyOwnerEmailAndStatusNot(
                        userId, viewerEmail, ApplicationStatus.WITHDRAWN));
        if (!allowed || user.getAvatarFile() == null) {
            throw notFound();
        }
        Resource resource = new FileSystemResource(directory.resolve(user.getAvatarFile()));
        if (!resource.exists()) {
            throw notFound();
        }
        return resource;
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}

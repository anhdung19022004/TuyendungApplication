package com.example.tuyendung.service;

import com.example.tuyendung.entity.Company;
import com.example.tuyendung.entity.CompanyImage;
import com.example.tuyendung.repository.CompanyImageRepository;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CompanyImageService {

    public static final int MAX_IMAGES = 8;

    private final CompanyImageRepository images;
    private final Path directory;

    public CompanyImageService(CompanyImageRepository images, @Value("${app.upload-dir}") String uploadDir) {
        this.images = images;
        this.directory = Path.of(uploadDir, "company").toAbsolutePath();
    }

    public List<CompanyImage> findByCompany(Long companyId) {
        return images.findByCompanyIdOrderById(companyId);
    }

    /** Trả về thông báo lỗi, hoặc null nếu tải lên thành công. */
    public String add(Company company, List<MultipartFile> files) {
        List<MultipartFile> chosen = files.stream().filter(file -> !file.isEmpty()).toList();
        if (chosen.isEmpty()) {
            return "Bạn chưa chọn ảnh";
        }
        if (images.countByCompanyId(company.getId()) + chosen.size() > MAX_IMAGES) {
            return "Mỗi công ty tối đa " + MAX_IMAGES + " ảnh";
        }
        // Kiểm tra hết trước khi lưu để không lưu dở dang
        List<String> extensions = chosen.stream().map(CompanyImageService::extensionOf).toList();
        if (extensions.contains(null)) {
            return "Chỉ nhận ảnh JPG hoặc PNG";
        }
        try {
            Files.createDirectories(directory);
            for (int i = 0; i < chosen.size(); i++) {
                // Tên file do hệ thống đặt, không dùng tên người dùng gửi lên
                String name = UUID.randomUUID() + extensions.get(i);
                chosen.get(i).transferTo(directory.resolve(name));
                images.save(new CompanyImage(company, name));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return null;
    }

    public Resource load(Long id) {
        CompanyImage image = images.findById(id).orElseThrow(CompanyImageService::notFound);
        Resource resource = new FileSystemResource(directory.resolve(image.getFileName()));
        if (!resource.exists()) {
            throw notFound();
        }
        return resource;
    }

    public void delete(Long id, String ownerEmail) {
        CompanyImage image = images.findByIdAndCompanyOwnerEmail(id, ownerEmail)
                .orElseThrow(CompanyImageService::notFound);
        images.delete(image);
        try {
            Files.deleteIfExists(directory.resolve(image.getFileName()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Nhận dạng theo nội dung file, không tin đuôi file. */
    static String extensionOf(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(4);
            if (head.length < 4) {
                return null;
            }
            if (head[0] == (byte) 0xFF && head[1] == (byte) 0xD8 && head[2] == (byte) 0xFF) {
                return ".jpg";
            }
            if (head[0] == (byte) 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G') {
                return ".png";
            }
            return null;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}

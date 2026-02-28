package com.badmintonclub.modules.upload.application;

import java.io.InputStream;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.badmintonclub.common.response.UploadResponse;
import jakarta.annotation.PostConstruct;

@Service
public class UploadService {

    @Value("${upload.dir}")
    private String uploadDir;

    @Value("${upload.public-base:/uploads}")
    private String publicBase;

    @Value("${upload.allowed-types:image/jpeg,image/png,image/webp}")
    private String allowedTypesCsv;

    @Value("${upload.max-file-size-mb:5}")
    private int maxMb;

    private Set<String> allowedTypes;

    @PostConstruct
    void init() {
        allowedTypes = Set.of(allowedTypesCsv.split("\\s*,\\s*"));
        try {
            Files.createDirectories(Paths.get(uploadDir));
        } catch (Exception e) {
            throw new IllegalStateException("Cannot create upload.dir=" + uploadDir, e);
        }
    }

    public UploadResponse uploadImage(MultipartFile file, String baseUrl) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("file is required");
        }

        long maxBytes = (long) maxMb * 1024 * 1024;
        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException("file too large (max " + maxMb + "MB)");
        }

        String contentType = String.valueOf(file.getContentType());
        if (!allowedTypes.contains(contentType)) {
            throw new IllegalArgumentException("invalid content type: " + contentType);
        }

        String ext = guessExt(contentType); // jpg/png/webp
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        Path target = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(filename);

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            throw new RuntimeException("upload failed", e);
        }

        // baseUrl: http://localhost:8080 hoặc https://domain
        String url = baseUrl + (publicBase.startsWith("/") ? publicBase : ("/" + publicBase)) + "/" + filename;

        return UploadResponse.builder()
                .url(url)
                .filename(filename)
                .bytes(file.getSize())
                .contentType(contentType)
                .build();
    }

    private String guessExt(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> "bin";
        };
    }
}
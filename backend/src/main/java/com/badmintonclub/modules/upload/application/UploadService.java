package com.badmintonclub.modules.upload.application;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.badmintonclub.common.response.UploadResponse;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UploadService {

    private final Cloudinary cloudinary;

    @Value("${upload.allowed-types:image/jpeg,image/png,image/webp}")
    private String allowedTypesCsv;

    @Value("${upload.max-file-size-mb:5}")
    private int maxMb;

    @Value("${upload.dir:./storage/uploads}")
    private String uploadDir;

    @Value("${upload.public-base:/uploads}")
    private String uploadPublicBase;

    @Value("${upload.public-origin:}")
    private String uploadPublicOrigin;

    @Value("${cloudinary.cloud-name:}")
    private String cloudinaryCloudName;

    @Value("${cloudinary.api-key:}")
    private String cloudinaryApiKey;

    @Value("${cloudinary.api-secret:}")
    private String cloudinaryApiSecret;

    private Set<String> allowedTypes;

    @PostConstruct
    void init() {
        allowedTypes = Set.of(allowedTypesCsv.split("\\s*,\\s*"));
    }

    public UploadResponse uploadImage(MultipartFile file) {
        validate(file);

        if (!isCloudinaryConfigured()) {
            return uploadToLocal(file);
        }

        try {
            return uploadToCloudinary(file);
        } catch (RuntimeException ex) {
            if (isCloudinaryDisabled(ex)) {
                return uploadToLocal(file);
            }
            throw ex;
        }
    }

    private void validate(MultipartFile file) {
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
    }

    private UploadResponse uploadToCloudinary(MultipartFile file) {
        String publicId = "badminton-club/" + UUID.randomUUID().toString().replace("-", "");

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "public_id", publicId,
                            "resource_type", "image",
                            "folder", "uploads"
                    )
            );

            String url = String.valueOf(result.get("secure_url"));
            return buildResponse(file, url);
        } catch (IOException e) {
            throw new RuntimeException("upload failed", e);
        }
    }

    private UploadResponse uploadToLocal(MultipartFile file) {
        String extension = resolveExtension(file);
        String storedFilename = UUID.randomUUID().toString().replace("-", "") + extension;
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = root.resolve(storedFilename).normalize();

        if (!target.startsWith(root)) {
            throw new RuntimeException("invalid upload path");
        }

        try {
            Files.createDirectories(root);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new RuntimeException("upload failed", e);
        }

        String publicBase = normalizePublicBase(uploadPublicBase);
        String publicUrl = toPublicUrl(publicBase + "/" + storedFilename);
        return buildResponse(file, publicUrl);
    }

    private UploadResponse buildResponse(MultipartFile file, String url) {
        return UploadResponse.builder()
                .url(url)
                .filename(file.getOriginalFilename())
                .bytes(file.getSize())
                .contentType(String.valueOf(file.getContentType()))
                .build();
    }

    private boolean isCloudinaryConfigured() {
        return hasText(cloudinaryCloudName) && hasText(cloudinaryApiKey) && hasText(cloudinaryApiSecret);
    }

    private boolean isCloudinaryDisabled(RuntimeException ex) {
        String message = ex.getMessage();
        if (!hasText(message)) {
            return false;
        }

        String normalized = message.toLowerCase(Locale.ROOT);
        return normalized.contains("cloud_name is disabled") || normalized.contains("must supply cloud_name");
    }

    private String toPublicUrl(String pathOrUrl) {
        String value = hasText(pathOrUrl) ? pathOrUrl.trim() : "";
        if (!hasText(value)) {
            return value;
        }

        String normalized = value.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
            return value;
        }

        String origin = normalizePublicOrigin(uploadPublicOrigin);
        if (!hasText(origin)) {
            return value.startsWith("/") ? value : "/" + value;
        }
        return origin + (value.startsWith("/") ? value : "/" + value);
    }

    private String normalizePublicOrigin(String value) {
        String origin = hasText(value) ? value.trim() : "";
        while (origin.endsWith("/")) {
            origin = origin.substring(0, origin.length() - 1);
        }
        return origin;
    }

    private String normalizePublicBase(String value) {
        String base = hasText(value) ? value.trim() : "/uploads";
        if (!base.startsWith("/")) {
            base = "/" + base;
        }
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private String resolveExtension(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename != null) {
            int dotIndex = filename.lastIndexOf('.');
            if (dotIndex >= 0 && dotIndex < filename.length() - 1) {
                return filename.substring(dotIndex).toLowerCase(Locale.ROOT);
            }
        }

        String contentType = String.valueOf(file.getContentType()).toLowerCase(Locale.ROOT);
        return switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}

package com.badmintonclub.modules.upload.application;

import java.io.IOException;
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

    private Set<String> allowedTypes;

    @PostConstruct
    void init() {
        allowedTypes = Set.of(allowedTypesCsv.split("\\s*,\\s*"));
    }

    public UploadResponse uploadImage(MultipartFile file) {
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
            String originalFilename = file.getOriginalFilename();

            return UploadResponse.builder()
                    .url(url)
                    .filename(originalFilename)
                    .bytes(file.getSize())
                    .contentType(contentType)
                    .build();

        } catch (IOException e) {
            throw new RuntimeException("upload failed", e);
        }
    }
}
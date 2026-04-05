package com.badmintonclub.modules.upload.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import com.badmintonclub.common.response.UploadResponse;
import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;

@ExtendWith(MockitoExtension.class)
@DisplayName("UploadService Unit Tests")
class UploadServiceTest {

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    private UploadService uploadService;

    @BeforeEach
    void setUp() {
        uploadService = new UploadService(cloudinary);
        ReflectionTestUtils.setField(uploadService, "allowedTypesCsv", "image/jpeg,image/png");
        ReflectionTestUtils.setField(uploadService, "maxMb", 1);
        ReflectionTestUtils.setField(uploadService, "uploadDir", "./target/test-uploads");
        ReflectionTestUtils.setField(uploadService, "uploadPublicBase", "/uploads");
        ReflectionTestUtils.setField(uploadService, "uploadPublicOrigin", "http://localhost:8080");
        ReflectionTestUtils.setField(uploadService, "cloudinaryCloudName", "demo");
        ReflectionTestUtils.setField(uploadService, "cloudinaryApiKey", "test-key");
        ReflectionTestUtils.setField(uploadService, "cloudinaryApiSecret", "test-secret");
        uploadService.init();
    }

    @Test
    @DisplayName("uploadImage should reject null file")
    void uploadImage_WithNullFile_ThrowsIllegalArgumentException() {
        assertThatThrownBy(() -> uploadService.uploadImage(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("file is required");
    }

    @Test
    @DisplayName("uploadImage should reject empty file")
    void uploadImage_WithEmptyFile_ThrowsIllegalArgumentException() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> uploadService.uploadImage(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("file is required");
    }

    @Test
    @DisplayName("uploadImage should reject oversized file")
    void uploadImage_WithOversizedFile_ThrowsIllegalArgumentException() {
        byte[] tooLarge = new byte[(1024 * 1024) + 1];
        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", tooLarge);

        assertThatThrownBy(() -> uploadService.uploadImage(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("file too large");
    }

    @Test
    @DisplayName("uploadImage should reject unsupported content type")
    void uploadImage_WithInvalidContentType_ThrowsIllegalArgumentException() {
        MockMultipartFile file = new MockMultipartFile("file", "doc.txt", "text/plain", "abc".getBytes());

        assertThatThrownBy(() -> uploadService.uploadImage(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid content type");
    }

    @Test
    @DisplayName("uploadImage should upload to Cloudinary and map response")
    void uploadImage_WithValidInput_ReturnsUploadResponse() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", "png-content".getBytes());

        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of("secure_url", "https://cdn.example.com/photo.png"));

        UploadResponse response = uploadService.uploadImage(file);

        assertThat(response.getUrl()).isEqualTo("https://cdn.example.com/photo.png");
        assertThat(response.getFilename()).isEqualTo("photo.png");
        assertThat(response.getBytes()).isEqualTo((long) "png-content".getBytes().length);
        assertThat(response.getContentType()).isEqualTo("image/png");
        verify(uploader).upload(any(byte[].class), anyMap());
    }

    @Test
    @DisplayName("uploadImage should wrap cloudinary IO failures")
    void uploadImage_WhenCloudinaryFails_ThrowsRuntimeException() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", "png-content".getBytes());

        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap())).thenThrow(new IOException("network"));

        assertThatThrownBy(() -> uploadService.uploadImage(file))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("upload failed")
                .hasCauseInstanceOf(IOException.class);
    }
}

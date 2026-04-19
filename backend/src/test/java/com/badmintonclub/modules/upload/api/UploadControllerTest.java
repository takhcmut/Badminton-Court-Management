package com.badmintonclub.modules.upload.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import com.badmintonclub.common.response.UploadResponse;
import com.badmintonclub.modules.auth.application.CustomUserDetailsService;
import com.badmintonclub.modules.auth.application.JwtService;
import com.badmintonclub.modules.upload.application.UploadService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
    "vnpay.hash-secret=test-secret",
    "vnpay.tmn-code=test-tmn-code"
})
@AutoConfigureMockMvc(addFilters = false)
class UploadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UploadService uploadService;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @MockBean
    private JwtService jwtService;

    @Test
    void testUpload_Success() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "image.png", "image/png", "test image content".getBytes());
        
        UploadResponse mockResponse = UploadResponse.builder()
                .url("http://localhost:8080/uploads/image.png")
                .build();

        when(uploadService.uploadImage(any())).thenReturn(mockResponse);

        mockMvc.perform(multipart("/api/uploads")
                .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("201 CREATED"))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.details.url").value("http://localhost:8080/uploads/image.png"));
    }
}
package com.badmintonclub.modules.upload.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.UploadResponse;
import com.badmintonclub.modules.upload.application.UploadService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
public class UploadController {

    private final UploadService uploadService;
    
    @PostMapping(consumes = "multipart/form-data")
    public ApiResponse<UploadResponse> upload(@RequestPart("file") MultipartFile file,
                                              HttpServletRequest request) {

        String baseUrl = getBaseUrl(request); // http(s)://host[:port]
        UploadResponse res = uploadService.uploadImage(file, baseUrl);

        return ApiResponse.<UploadResponse>builder()
                .code(HttpStatus.CREATED.toString())
                .status(HttpStatus.CREATED)
                .details(res)
                .build();
    }

    private String getBaseUrl(HttpServletRequest req) {
        String scheme = req.getScheme();
        String host = req.getServerName();
        int port = req.getServerPort();

        boolean defaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);

        return defaultPort ? (scheme + "://" + host) : (scheme + "://" + host + ":" + port);
    }
}
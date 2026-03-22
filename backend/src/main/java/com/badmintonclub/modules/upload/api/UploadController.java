package com.badmintonclub.modules.upload.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.UploadResponse;
import com.badmintonclub.modules.upload.application.UploadService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
public class UploadController {

    private final UploadService uploadService;

    @PostMapping(consumes = "multipart/form-data")
    public ApiResponse<UploadResponse> upload(@RequestPart("file") MultipartFile file) {
        UploadResponse res = uploadService.uploadImage(file);

        return ApiResponse.<UploadResponse>builder()
                .code(HttpStatus.CREATED.toString())
                .status(HttpStatus.CREATED)
                .details(res)
                .build();
    }
}
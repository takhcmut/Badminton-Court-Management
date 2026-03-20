package com.badmintonclub.common.response;

import org.springframework.http.HttpStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ApiResponse<T> {
    private String code;
    private HttpStatus status;
    private T details;

    public static <T> ApiResponse<T> of(String code, HttpStatus status, T details) {
        return ApiResponse.<T>builder()
                .code(code)
                .status(status)
                .details(details)
                .build();
    }
}
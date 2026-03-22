package com.badmintonclub.modules.auth.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.auth.ForgotPasswordRequest;
import com.badmintonclub.common.request.auth.LoginRequest;
import com.badmintonclub.common.request.auth.RegisterRequest;
import com.badmintonclub.common.request.auth.ResetPasswordRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.auth.AuthResponse;
import com.badmintonclub.common.response.auth.MessageResponse;
import com.badmintonclub.modules.auth.application.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.of(
                HttpStatus.CREATED.toString(),
                HttpStatus.CREATED,
                authService.register(request)
        );
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.of(
                HttpStatus.OK.toString(),
                HttpStatus.OK,
                authService.login(request)
        );
    }

    @PostMapping("/forgot-password")
    public ApiResponse<MessageResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return ApiResponse.of(
                HttpStatus.OK.toString(),
                HttpStatus.OK,
                authService.forgotPassword(request)
        );
    }

    @PostMapping("/reset-password")
    public ApiResponse<MessageResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return ApiResponse.of(
                HttpStatus.OK.toString(),
                HttpStatus.OK,
                authService.resetPassword(request)
        );
    }
}
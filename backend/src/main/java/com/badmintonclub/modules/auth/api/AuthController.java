package com.badmintonclub.modules.auth.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.auth.LoginRequest;
import com.badmintonclub.common.request.auth.RegisterRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.auth.AuthResponse;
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
        return ApiResponse.<AuthResponse>builder()
                .code(HttpStatus.CREATED.toString())
                .status(HttpStatus.CREATED)
                .details(authService.register(request))
                .build();
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.<AuthResponse>builder()
                .code(HttpStatus.OK.toString())
                .status(HttpStatus.OK)
                .details(authService.login(request))
                .build();
    }
}
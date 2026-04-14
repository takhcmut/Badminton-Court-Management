package com.badmintonclub.common.request.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {

    @NotBlank(message = "Full name is required")
    private String fullName;

    @Email(message = "Email is invalid")
    @NotBlank(message = "Email is required")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;

    // FE is sending "USER" or "OWNER"
    @NotBlank(message = "Account type is required")
    private String accountType;

    @Size(max = 60, message = "Skill level must be <= 60 characters")
    private String skillLevel;
}

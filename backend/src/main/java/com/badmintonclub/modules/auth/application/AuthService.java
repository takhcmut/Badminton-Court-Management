package com.badmintonclub.modules.auth.application;

import java.time.OffsetDateTime;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.request.auth.ForgotPasswordRequest;
import com.badmintonclub.common.request.auth.LoginRequest;
import com.badmintonclub.common.request.auth.RegisterRequest;
import com.badmintonclub.common.request.auth.ResetPasswordRequest;
import com.badmintonclub.common.response.auth.AuthResponse;
import com.badmintonclub.common.response.auth.AuthUserResponse;
import com.badmintonclub.common.response.auth.MessageResponse;
import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.domain.model.UserStatus;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.application.EmailService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Set<String> ALLOWED_SKILL_LEVELS = Set.of(
            "All Levels",
            "Beginner",
            "Beginner-Intermediate",
            "Intermediate",
            "Advanced"
    );

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("400", "Email already exists");
        }

        GlobalRole role = mapAccountType(request.getAccountType());
        String skillLevel = canonicalSkillLevel(request.getSkillLevel(), role);

        UserEntity user = UserEntity.builder()
                .email(email)
                .fullName(request.getFullName().trim())
                .skillLevel(skillLevel)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .status(UserStatus.ACTIVE)
                .build();

        user.getGlobalRoles().add(role);

        UserEntity saved = userRepository.save(user);

        String token = jwtService.generateAccessToken(saved);

        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .user(toUserResponse(saved))
                .build();
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("400", "Invalid email or password"));

        if (user.getDeletedAt() != null) {
            throw new BadRequestException("400", "Account has been deleted");
        }

        if (user.getStatus() == UserStatus.LOCKED) {
            throw new BadRequestException("400", "Account is locked");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BadRequestException("400", "Account is inactive");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BadRequestException("400", "Invalid email or password");
        }

        user.setLastLoginAt(OffsetDateTime.now());

        String token = jwtService.generateAccessToken(user);

        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .user(toUserResponse(user))
                .build();
    }

    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("400", "Email does not exist"));

        if (user.getDeletedAt() != null) {
            throw new BadRequestException("400", "Account has been deleted");
        }

        if (user.getStatus() == UserStatus.LOCKED) {
            throw new BadRequestException("400", "Account is locked");
        }

        String code = generateResetCode();

        user.setPasswordResetCode(code);
        user.setPasswordResetExpiredAt(OffsetDateTime.now().plusMinutes(10));

        emailService.sendSimpleMail(
                user.getEmail(),
                "Password Reset Code",
                """
                Hello,

                You requested to reset your password.
                Your verification code is: %s

                This code will expire in 10 minutes.

                If you did not request this, please ignore this email.
                """.formatted(code)
        );

        return MessageResponse.builder()
                .message("Reset code sent successfully")
                .build();
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("400", "Passwords do not match");
        }

        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("400", "Invalid email or verification code"));

        if (user.getPasswordResetCode() == null || user.getPasswordResetExpiredAt() == null) {
            throw new BadRequestException("400", "Invalid or expired verification code");
        }

        if (!user.getPasswordResetCode().equals(request.getCode().trim())) {
            throw new BadRequestException("400", "Invalid or expired verification code");
        }

        if (user.getPasswordResetExpiredAt().isBefore(OffsetDateTime.now())) {
            throw new BadRequestException("400", "Verification code has expired");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordResetCode(null);
        user.setPasswordResetExpiredAt(null);

        return MessageResponse.builder()
                .message("Password reset successfully")
                .build();
    }

    private String generateResetCode() {
        int number = 100000 + new Random().nextInt(900000);
        return String.valueOf(number);
    }

    private AuthUserResponse toUserResponse(UserEntity user) {
        Set<String> roles = user.getGlobalRoles()
                .stream()
                .map(Enum::name)
                .collect(Collectors.toSet());

        return AuthUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .skillLevel(user.getSkillLevel())
                .roles(roles)
                .build();
    }

    private GlobalRole mapAccountType(String accountType) {
        String value = accountType == null ? "" : accountType.trim().toUpperCase();

        return switch (value) {
            case "PLAYER", "GUEST_PLAYER" -> GlobalRole.GUEST_PLAYER;
            case "ADMIN" -> GlobalRole.ADMIN;
            case "OWNER", "OWNER_ADMIN" -> GlobalRole.OWNER;
            case "STAFF" -> GlobalRole.STAFF;
            case "CLUB_LEADER" -> GlobalRole.CLUB_LEADER;
            case "CLUB_MEMBER" -> GlobalRole.CLUB_MEMBER;
            default -> throw new BadRequestException("400", "Invalid account type");
        };
    }

    private String canonicalSkillLevel(String rawSkillLevel, GlobalRole role) {
        String trimmed = rawSkillLevel == null ? "" : rawSkillLevel.trim();
        if (trimmed.isEmpty()) {
            return isPlayerLikeRole(role) ? "Beginner" : null;
        }

        return ALLOWED_SKILL_LEVELS.stream()
            .filter(option -> option.equalsIgnoreCase(trimmed))
            .findFirst()
            .orElseThrow(() -> new BadRequestException("400", "Invalid skill level"));
    }

    private boolean isPlayerLikeRole(GlobalRole role) {
        return role == GlobalRole.GUEST_PLAYER
            || role == GlobalRole.CLUB_MEMBER
            || role == GlobalRole.CLUB_LEADER;
    }
}

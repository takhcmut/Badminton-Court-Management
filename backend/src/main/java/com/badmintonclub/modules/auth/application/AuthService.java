package com.badmintonclub.modules.auth.application;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.request.auth.LoginRequest;
import com.badmintonclub.common.request.auth.RegisterRequest;
import com.badmintonclub.common.response.auth.AuthResponse;
import com.badmintonclub.common.response.auth.AuthUserResponse;
import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.domain.model.UserStatus;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("400", "Email already exists");
        }

        GlobalRole role = mapAccountType(request.getAccountType());

        UserEntity user = UserEntity.builder()
                .email(email)
                .fullName(request.getFullName().trim())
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

    private AuthUserResponse toUserResponse(UserEntity user) {
        Set<String> roles = user.getGlobalRoles()
                .stream()
                .map(Enum::name)
                .collect(Collectors.toSet());

        return AuthUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .roles(roles)
                .build();
    }

    private GlobalRole mapAccountType(String accountType) {
        String value = accountType == null ? "" : accountType.trim().toUpperCase();

        return switch (value) {
            case "PLAYER", "GUEST_PLAYER" -> GlobalRole.GUEST_PLAYER;
            case "ADMIN", "OWNER" -> GlobalRole.ADMIN;
            case "STAFF" -> GlobalRole.STAFF;
            case "CLUB_LEADER" -> GlobalRole.CLUB_LEADER;
            case "CLUB_MEMBER" -> GlobalRole.CLUB_MEMBER;
            default -> throw new BadRequestException("400", "Invalid account type");
        };
    }
}
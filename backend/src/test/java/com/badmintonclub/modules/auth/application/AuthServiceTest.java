package com.badmintonclub.modules.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.request.auth.ForgotPasswordRequest;
import com.badmintonclub.common.request.auth.LoginRequest;
import com.badmintonclub.common.request.auth.RegisterRequest;
import com.badmintonclub.common.request.auth.ResetPasswordRequest;
import com.badmintonclub.common.response.auth.AuthResponse;
import com.badmintonclub.common.response.auth.MessageResponse;
import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.domain.model.UserStatus;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.application.EmailService;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("register should normalize input, persist user, and return access token")
    void register_WithValidRequest_ReturnsAuthResponse() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("  PLAYER@Example.com ");
        request.setFullName("  Player One  ");
        request.setPassword("password123");
        request.setAccountType("player");

        when(userRepository.existsByEmail("player@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateAccessToken(any(UserEntity.class))).thenReturn("jwt-token");

        AuthResponse response = authService.register(request);

        assertThat(response.getAccessToken()).isEqualTo("jwt-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getUser().getEmail()).isEqualTo("player@example.com");
        assertThat(response.getUser().getFullName()).isEqualTo("Player One");
        assertThat(response.getUser().getRoles()).contains("GUEST_PLAYER");

        ArgumentCaptor<UserEntity> userCaptor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(userCaptor.capture());
        UserEntity savedUser = userCaptor.getValue();

        assertThat(savedUser.getEmail()).isEqualTo("player@example.com");
        assertThat(savedUser.getFullName()).isEqualTo("Player One");
        assertThat(savedUser.getPasswordHash()).isEqualTo("encoded-password");
        assertThat(savedUser.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(savedUser.getGlobalRoles()).containsExactly(GlobalRole.GUEST_PLAYER);
    }

    @Test
    @DisplayName("register should create owner accounts with OWNER role only")
    void register_WithOwnerAccountType_ReturnsOwnerRoleOnly() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("owner@example.com");
        request.setFullName("Court Owner");
        request.setPassword("password123");
        request.setAccountType("OWNER");

        when(userRepository.existsByEmail("owner@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateAccessToken(any(UserEntity.class))).thenReturn("owner-token");

        AuthResponse response = authService.register(request);

        assertThat(response.getUser().getRoles()).containsExactlyInAnyOrder("OWNER");

        ArgumentCaptor<UserEntity> userCaptor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getGlobalRoles()).containsExactlyInAnyOrder(GlobalRole.OWNER);
    }

    @Test
    @DisplayName("register should reject duplicate email")
    void register_WithDuplicateEmail_ThrowsBadRequestException() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("  duplicate@example.com ");
        request.setFullName("Duplicate User");
        request.setPassword("password123");
        request.setAccountType("staff");

        when(userRepository.existsByEmail("duplicate@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Email already exists");
    }

    @Test
    @DisplayName("login should reject locked account")
    void login_WithLockedAccount_ThrowsBadRequestException() {
        LoginRequest request = new LoginRequest();
        request.setEmail("locked@example.com");
        request.setPassword("password123");

        UserEntity user = baseUser("locked@example.com");
        user.setStatus(UserStatus.LOCKED);

        when(userRepository.findByEmail("locked@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Account is locked");
    }

    @Test
    @DisplayName("login should reject invalid password")
    void login_WithWrongPassword_ThrowsBadRequestException() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("wrong-password");

        UserEntity user = baseUser("user@example.com");

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "hashed-password")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid email or password");
    }

    @Test
    @DisplayName("login should update lastLoginAt and return token for active account")
    void login_WithValidCredentials_ReturnsAuthResponse() {
        LoginRequest request = new LoginRequest();
        request.setEmail(" USER@example.com ");
        request.setPassword("password123");

        UserEntity user = baseUser("user@example.com");

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashed-password")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("token-login");

        AuthResponse response = authService.login(request);

        assertThat(response.getAccessToken()).isEqualTo("token-login");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getUser().getEmail()).isEqualTo("user@example.com");
        assertThat(user.getLastLoginAt()).isNotNull();
    }

    @Test
    @DisplayName("forgotPassword should set code, expiry, and send email")
    void forgotPassword_WithValidUser_SetsResetStateAndSendsMail() {
        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("  reset@example.com ");

        UserEntity user = baseUser("reset@example.com");
        OffsetDateTime startedAt = OffsetDateTime.now();

        when(userRepository.findByEmail("reset@example.com")).thenReturn(Optional.of(user));

        MessageResponse response = authService.forgotPassword(request);

        assertThat(response.getMessage()).isEqualTo("Reset code sent successfully");
        assertThat(user.getPasswordResetCode()).matches("\\d{6}");
        assertThat(user.getPasswordResetExpiredAt()).isAfter(startedAt.plusMinutes(9));

        verify(emailService).sendSimpleMail(
                eq("reset@example.com"),
                eq("Password Reset Code"),
                contains(user.getPasswordResetCode())
        );
    }

    @Test
    @DisplayName("resetPassword should reject mismatched passwords before repository lookup")
    void resetPassword_WithMismatchedPasswords_ThrowsBadRequestException() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setEmail("user@example.com");
        request.setCode("123456");
        request.setNewPassword("new-pass-1");
        request.setConfirmPassword("new-pass-2");

        assertThatThrownBy(() -> authService.resetPassword(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Passwords do not match");

        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    @DisplayName("resetPassword should reject invalid verification code")
    void resetPassword_WithWrongCode_ThrowsBadRequestException() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setEmail("user@example.com");
        request.setCode("000000");
        request.setNewPassword("new-password");
        request.setConfirmPassword("new-password");

        UserEntity user = baseUser("user@example.com");
        user.setPasswordResetCode("123456");
        user.setPasswordResetExpiredAt(OffsetDateTime.now().plusMinutes(5));

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.resetPassword(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid or expired verification code");
    }

    @Test
    @DisplayName("resetPassword should reject expired verification code")
    void resetPassword_WithExpiredCode_ThrowsBadRequestException() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setEmail("user@example.com");
        request.setCode("123456");
        request.setNewPassword("new-password");
        request.setConfirmPassword("new-password");

        UserEntity user = baseUser("user@example.com");
        user.setPasswordResetCode("123456");
        user.setPasswordResetExpiredAt(OffsetDateTime.now().minusMinutes(1));

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.resetPassword(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Verification code has expired");
    }

    @Test
    @DisplayName("resetPassword should update password and clear reset fields")
    void resetPassword_WithValidCode_UpdatesPassword() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setEmail("  user@example.com ");
        request.setCode("123456");
        request.setNewPassword("new-password");
        request.setConfirmPassword("new-password");

        UserEntity user = baseUser("user@example.com");
        user.setPasswordResetCode("123456");
        user.setPasswordResetExpiredAt(OffsetDateTime.now().plusMinutes(5));

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        MessageResponse response = authService.resetPassword(request);

        assertThat(response.getMessage()).isEqualTo("Password reset successfully");
        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        assertThat(user.getPasswordResetCode()).isNull();
        assertThat(user.getPasswordResetExpiredAt()).isNull();
        verify(passwordEncoder).encode("new-password");
    }

    private UserEntity baseUser(String email) {
        return UserEntity.builder()
                .email(email)
                .fullName("Test User")
                .passwordHash("hashed-password")
                .status(UserStatus.ACTIVE)
                .build();
    }
}

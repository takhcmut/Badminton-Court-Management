package com.badmintonclub.modules.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;

import io.jsonwebtoken.security.WeakKeyException;

@DisplayName("JwtService Tests")
class JwtServiceTest {

    @Test
    @DisplayName("Should generate and validate access token")
    void generateAndValidateAccessToken() {
        JwtService jwtService = new JwtService("test-jwt-secret-key-for-tests-1234567890", 60_000L);

        UUID userId = UUID.randomUUID();
        UserEntity user = UserEntity.builder()
                .id(userId)
                .email("staff@example.com")
                .fullName("Staff User")
                .passwordHash("hashed")
            .globalRoles(Set.of(GlobalRole.STAFF))
                .build();

        String token = jwtService.generateAccessToken(user);

        assertThat(token).isNotBlank();
        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(userId);
    }

    @Test
    @DisplayName("Should reject secrets shorter than 32 bytes")
    void rejectsWeakSecret() {
        assertThatThrownBy(() -> new JwtService("short-secret", 60_000L))
                .isInstanceOf(WeakKeyException.class)
                .hasMessageContaining("not secure enough");
    }
}

package com.badmintonclub.modules.auth.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.domain.model.UserStatus;

@Entity
@Table(name = "auth_users", schema = "app")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserEntity {

    @Id
    @Builder.Default
    private UUID id = UUID.randomUUID();

    @Column(name = "email", nullable = false, unique = true, columnDefinition = "CITEXT")
    private String email;

    @Column(name = "phone", unique = true, length = 20)
    private String phone;

    @Column(name = "full_name", length = 150)
    private String fullName;

    @Column(name = "skill_level", length = 60)
    private String skillLevel;

    @Column(name = "password_hash", nullable = false, columnDefinition = "TEXT")
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "user_status")
    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "last_login_at")
    private OffsetDateTime lastLoginAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    @Column(name = "password_reset_code", length = 20)
    private String passwordResetCode;

    @Column(name = "password_reset_expired_at")
    private OffsetDateTime passwordResetExpiredAt;

    @Column(name = "in_app_notifications_enabled", nullable = false)
    @Builder.Default
    private Boolean inAppNotificationsEnabled = true;

    @Column(name = "email_notifications_enabled", nullable = false)
    @Builder.Default
    private Boolean emailNotificationsEnabled = true;

    @Column(name = "booking_updates_enabled", nullable = false)
    @Builder.Default
    private Boolean bookingUpdatesEnabled = true;

    @Column(name = "club_updates_enabled", nullable = false)
    @Builder.Default
    private Boolean clubUpdatesEnabled = true;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
        name = "auth_user_global_roles",
        schema = "app",
        joinColumns = @JoinColumn(name = "user_id")
    )
    @Column(name = "role", nullable = false, columnDefinition = "global_role")
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Builder.Default
    private Set<GlobalRole> globalRoles = new HashSet<>();

    @PrePersist
    public void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (status == null) {
            status = UserStatus.ACTIVE;
        }
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
        if (inAppNotificationsEnabled == null) {
            inAppNotificationsEnabled = true;
        }
        if (emailNotificationsEnabled == null) {
            emailNotificationsEnabled = true;
        }
        if (bookingUpdatesEnabled == null) {
            bookingUpdatesEnabled = true;
        }
        if (clubUpdatesEnabled == null) {
            clubUpdatesEnabled = true;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

package com.badmintonclub.modules.booking.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "booking_invites", schema = "app",
       uniqueConstraints = @UniqueConstraint(name = "uq_booking_invite_unique",
               columnNames = {"booking_order_id", "invited_user_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingInviteEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_order_id", nullable = false)
    private BookingOrderEntity bookingOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invited_user_id", nullable = false)
    private UserEntity invitedUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invited_by_user_id", nullable = false)
    private UserEntity invitedByUser;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private BookingInviteStatus status;

    @Column(columnDefinition = "text")
    private String message;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private UserEntity reviewedBy;

    private OffsetDateTime reviewedAt;

    @Column(columnDefinition = "text")
    private String rejectionReason;

    private OffsetDateTime cancelledAt;

    @Column(columnDefinition = "text")
    private String cancellationReason;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(nullable = false)
    private OffsetDateTime updatedAt;
    
    @PrePersist
    @SuppressWarnings("unused")
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) {
            this.status = BookingInviteStatus.PENDING;
        }
    }
    
    @PreUpdate
    @SuppressWarnings("unused")
    void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}
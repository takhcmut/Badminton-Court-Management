package com.badmintonclub.modules.booking.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "booking_participants",
        schema = "app",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_booking_participants_item_user",
                columnNames = {"booking_item_id", "user_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingParticipantEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_item_id", nullable = false)
    private BookingItemEntity bookingItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "joined_by_invite_id")
    private UUID joinedByInviteId;

    @Column(name = "is_host", nullable = false)
    private boolean isHost;

    @Column(name = "cancelled_at")
    private OffsetDateTime cancelledAt;

    @Column(name = "cancellation_reason")
    private String cancellationReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}
package com.badmintonclub.modules.booking.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "booking_participants", schema = "app",
       uniqueConstraints = @UniqueConstraint(columnNames = {"booking_order_id", "user_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingParticipantEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_order_id", nullable = false)
    private BookingOrderEntity bookingOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "joined_by_invite_id")
    private UUID joinedByInviteId;

    @Column(nullable = false)
    private Boolean isHost;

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
        if (this.isHost == null) {
            this.isHost = false;
        }
    }

    @PreUpdate
    @SuppressWarnings("unused")
    void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}
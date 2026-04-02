package com.badmintonclub.modules.booking.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "booking_item_representatives", schema = "app")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingItemRepresentativeEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_item_id", nullable = false, unique = true)
    private BookingItemEntity bookingItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "representative_user_id", nullable = false)
    private UserEntity representativeUser;

    @Column(name = "note")
    private String note;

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
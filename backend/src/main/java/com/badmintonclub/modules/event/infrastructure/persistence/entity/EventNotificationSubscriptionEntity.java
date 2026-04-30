package com.badmintonclub.modules.event.infrastructure.persistence.entity;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "event_notification_subscriptions",
        schema = "app",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_event_notification_user_event",
                columnNames = {"event_id", "user_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventNotificationSubscriptionEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private EventEntity event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "one_day_before", nullable = false)
    @Builder.Default
    private Boolean oneDayBefore = true;

    @Column(name = "one_hour_before", nullable = false)
    @Builder.Default
    private Boolean oneHourBefore = true;

    @Column(name = "registration_opens", nullable = false)
    @Builder.Default
    private Boolean registrationOpens = false;

    @Column(name = "event_changes", nullable = false)
    @Builder.Default
    private Boolean eventChanges = true;

    @Column(name = "slot_available", nullable = false)
    @Builder.Default
    private Boolean slotAvailable = false;

    @Column(name = "subscribed", nullable = false)
    @Builder.Default
    private Boolean subscribed = false;

    @Column(name = "subscribed_at", nullable = false)
    private OffsetDateTime subscribedAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (oneDayBefore == null) {
            oneDayBefore = true;
        }
        if (oneHourBefore == null) {
            oneHourBefore = true;
        }
        if (registrationOpens == null) {
            registrationOpens = false;
        }
        if (eventChanges == null) {
            eventChanges = true;
        }
        if (slotAvailable == null) {
            slotAvailable = false;
        }
        if (subscribed == null) {
            subscribed = false;
        }
        if (subscribedAt == null) {
            subscribedAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

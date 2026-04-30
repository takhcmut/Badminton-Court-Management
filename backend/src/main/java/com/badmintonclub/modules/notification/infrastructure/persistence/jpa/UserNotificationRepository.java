package com.badmintonclub.modules.notification.infrastructure.persistence.jpa;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.notification.infrastructure.persistence.entity.UserNotificationEntity;

public interface UserNotificationRepository extends JpaRepository<UserNotificationEntity, UUID> {

    List<UserNotificationEntity> findTop20ByRecipientUserIdOrderByCreatedAtDesc(UUID recipientUserId);

    long countByRecipientUserIdAndReadAtIsNull(UUID recipientUserId);

    boolean existsByRecipientUserIdAndSourceEventTypeAndSourceAggregateId(
            UUID recipientUserId,
            String sourceEventType,
            UUID sourceAggregateId
    );

    @Modifying
    @Query("""
        update UserNotificationEntity notification
        set notification.readAt = :readAt
        where notification.recipientUserId = :recipientUserId
          and notification.readAt is null
    """)
    int markAllAsRead(
            @Param("recipientUserId") UUID recipientUserId,
            @Param("readAt") OffsetDateTime readAt
    );
}

package com.badmintonclub.modules.notification.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.response.notification.NotificationInboxResponse;
import com.badmintonclub.common.response.notification.NotificationItemResponse;
import com.badmintonclub.modules.notification.infrastructure.persistence.entity.UserNotificationEntity;
import com.badmintonclub.modules.notification.infrastructure.persistence.jpa.UserNotificationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationInboxService {

    private final UserNotificationRepository userNotificationRepository;

    @Transactional(readOnly = true)
    public NotificationInboxResponse getInbox(UUID recipientUserId) {
        List<UserNotificationEntity> items = userNotificationRepository
            .findTop20ByRecipientUserIdOrderByCreatedAtDesc(recipientUserId);

        return NotificationInboxResponse.builder()
            .unreadCount(userNotificationRepository.countByRecipientUserIdAndReadAtIsNull(recipientUserId))
            .items(items.stream().map(this::toResponse).toList())
            .build();
    }

    @Transactional
    public NotificationInboxResponse markAllAsRead(UUID recipientUserId) {
        userNotificationRepository.markAllAsRead(recipientUserId, OffsetDateTime.now());
        return getInbox(recipientUserId);
    }

    @Transactional
    public NotificationInboxResponse markAsRead(UUID recipientUserId, UUID notificationId) {
        userNotificationRepository.findById(notificationId).ifPresent(notification -> {
            if (recipientUserId.equals(notification.getRecipientUserId()) && notification.getReadAt() == null) {
                notification.setReadAt(OffsetDateTime.now());
                userNotificationRepository.save(notification);
            }
        });

        return getInbox(recipientUserId);
    }

    private NotificationItemResponse toResponse(UserNotificationEntity notification) {
        return NotificationItemResponse.builder()
            .id(notification.getId())
            .type(notification.getType())
            .title(notification.getTitle())
            .message(notification.getMessage())
            .actionUrl(notification.getActionUrl())
            .read(notification.getReadAt() != null)
            .createdAt(notification.getCreatedAt())
            .readAt(notification.getReadAt())
            .build();
    }
}

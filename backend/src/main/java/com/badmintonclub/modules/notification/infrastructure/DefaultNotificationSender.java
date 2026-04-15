package com.badmintonclub.modules.notification.infrastructure;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.infrastructure.persistence.entity.UserNotificationEntity;
import com.badmintonclub.modules.notification.infrastructure.persistence.jpa.UserNotificationRepository;
import com.badmintonclub.modules.notification.provider.NotificationSender;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DefaultNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(DefaultNotificationSender.class);
    private final UserNotificationRepository userNotificationRepository;
    private final UserRepository userRepository;

    @Override
    public void send(NotificationMessage message) {
        UUID recipientUserId = parseRecipient(message.getRecipient());
        if (recipientUserId == null) {
            log.info("Notification skipped. channel={}, recipient={}, subject={}",
                message.getChannel(), message.getRecipient(), message.getSubject());
            return;
        }

        UserEntity recipient = userRepository.findById(recipientUserId).orElse(null);
        if (recipient == null || !isNotificationEnabled(recipient, message)) {
            return;
        }

        UserNotificationEntity entity = UserNotificationEntity.builder()
            .recipientUserId(recipientUserId)
            .channel(message.getChannel())
            .type(hasText(message.getType()) ? message.getType() : "general")
            .title(hasText(message.getSubject()) ? message.getSubject() : "Notification")
            .message(hasText(message.getContent()) ? message.getContent() : "")
            .actionUrl(message.getActionUrl())
            .sourceEventType(message.getSourceEventType())
            .sourceAggregateId(message.getSourceAggregateId())
            .build();

        userNotificationRepository.save(entity);
    }

    private boolean isNotificationEnabled(UserEntity recipient, NotificationMessage message) {
        String channel = normalize(message.getChannel());
        String type = normalize(message.getType());

        if (isInAppChannel(channel) && !Boolean.TRUE.equals(recipient.getInAppNotificationsEnabled())) {
            return false;
        }

        if (isEmailChannel(channel) && !Boolean.TRUE.equals(recipient.getEmailNotificationsEnabled())) {
            return false;
        }

        if (type.startsWith("BOOKING") && !Boolean.TRUE.equals(recipient.getBookingUpdatesEnabled())) {
            return false;
        }

        if (type.startsWith("CLUB") && !Boolean.TRUE.equals(recipient.getClubUpdatesEnabled())) {
            return false;
        }

        return true;
    }

    private UUID parseRecipient(String recipient) {
        try {
            return hasText(recipient) ? UUID.fromString(recipient.trim()) : null;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private boolean isInAppChannel(String channel) {
        return !hasText(channel) || "SYSTEM".equals(channel) || "IN_APP".equals(channel);
    }

    private boolean isEmailChannel(String channel) {
        return "EMAIL".equals(channel);
    }

    private String normalize(String value) {
        return hasText(value) ? value.trim().toUpperCase() : "";
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}

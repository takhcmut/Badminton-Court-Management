package com.badmintonclub.modules.notification.infrastructure;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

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

    @Override
    public void send(NotificationMessage message) {
        UUID recipientUserId = parseRecipient(message.getRecipient());
        if (recipientUserId == null) {
            log.info("Notification skipped. channel={}, recipient={}, subject={}",
                message.getChannel(), message.getRecipient(), message.getSubject());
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

    private UUID parseRecipient(String recipient) {
        try {
            return hasText(recipient) ? UUID.fromString(recipient.trim()) : null;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}

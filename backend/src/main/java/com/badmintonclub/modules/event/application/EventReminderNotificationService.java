package com.badmintonclub.modules.event.application;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.modules.event.domain.model.EventStatus;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventNotificationSubscriptionEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventNotificationSubscriptionRepository;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.infrastructure.persistence.jpa.UserNotificationRepository;
import com.badmintonclub.modules.notification.provider.NotificationSender;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EventReminderNotificationService {

    private static final String REMINDER_1_DAY = "EVENT_REMINDER_1_DAY";
    private static final String REMINDER_1_HOUR = "EVENT_REMINDER_1_HOUR";
    private static final int DUE_WINDOW_MINUTES = 2;

    private final EventNotificationSubscriptionRepository subscriptionRepository;
    private final UserNotificationRepository notificationRepository;
    private final NotificationSender notificationSender;
    private final Clock clock;

    @Scheduled(fixedDelay = 60000)
    public void sendDueReminders() {
        sendDueReminders(OffsetDateTime.now(clock));
    }

    @Transactional
    public void sendDueReminders(OffsetDateTime now) {
        OffsetDateTime oneDayTarget = now.plusDays(1);
        sendReminders(
                subscriptionRepository.findBySubscribedTrueAndOneDayBeforeTrueAndEvent_StartDatetimeBetween(
                        oneDayTarget.minusMinutes(DUE_WINDOW_MINUTES),
                        oneDayTarget.plusMinutes(DUE_WINDOW_MINUTES)
                ),
                REMINDER_1_DAY,
                "Event starts in 1 day",
                " starts in 1 day."
        );

        OffsetDateTime oneHourTarget = now.plusHours(1);
        sendReminders(
                subscriptionRepository.findBySubscribedTrueAndOneHourBeforeTrueAndEvent_StartDatetimeBetween(
                        oneHourTarget.minusMinutes(DUE_WINDOW_MINUTES),
                        oneHourTarget.plusMinutes(DUE_WINDOW_MINUTES)
                ),
                REMINDER_1_HOUR,
                "Event starts in 1 hour",
                " starts in 1 hour."
        );
    }

    private void sendReminders(
            List<EventNotificationSubscriptionEntity> subscriptions,
            String sourceEventType,
            String subject,
            String contentSuffix
    ) {
        for (EventNotificationSubscriptionEntity subscription : subscriptions) {
            EventEntity event = subscription.getEvent();
            if (event == null || event.getStatus() == EventStatus.CANCELLED || subscription.getUser() == null) {
                continue;
            }
            UUID recipientId = subscription.getUser().getId();
            if (notificationRepository.existsByRecipientUserIdAndSourceEventTypeAndSourceAggregateId(
                    recipientId,
                    sourceEventType,
                    event.getId()
            )) {
                continue;
            }

            notificationSender.send(NotificationMessage.builder()
                    .channel("IN_APP")
                    .recipient(recipientId.toString())
                    .subject(subject)
                    .content(event.getTitle() + contentSuffix)
                    .type("event")
                    .actionUrl("/events/" + event.getId())
                    .sourceEventType(sourceEventType)
                    .sourceAggregateId(event.getId())
                    .build());
        }
    }
}

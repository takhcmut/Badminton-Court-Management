package com.badmintonclub.modules.event.application;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.event.domain.model.EventStatus;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventNotificationSubscriptionEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventNotificationSubscriptionRepository;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.infrastructure.persistence.jpa.UserNotificationRepository;
import com.badmintonclub.modules.notification.provider.NotificationSender;

@ExtendWith(MockitoExtension.class)
class EventReminderNotificationServiceTest {

    @Mock
    private EventNotificationSubscriptionRepository subscriptionRepository;

    @Mock
    private UserNotificationRepository notificationRepository;

    @Mock
    private NotificationSender notificationSender;

    private final Clock clock = Clock.fixed(Instant.parse("2026-04-30T00:00:00Z"), ZoneOffset.UTC);

    private EventReminderNotificationService service;

    @Test
    @DisplayName("one hour reminder sends in-app notification once for subscribed users")
    void sendDueReminders_SendsOneHourReminderOnce() {
        service = new EventReminderNotificationService(subscriptionRepository, notificationRepository, notificationSender, clock);
        UUID eventId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now(clock);
        EventEntity event = EventEntity.builder()
                .id(eventId)
                .title("Morning doubles")
                .status(EventStatus.OPEN_REGISTRATION)
                .startDatetime(now.plusHours(1))
                .build();
        EventNotificationSubscriptionEntity subscription = EventNotificationSubscriptionEntity.builder()
                .event(event)
                .user(UserEntity.builder().id(userId).build())
                .subscribed(true)
                .oneHourBefore(true)
                .build();
        when(subscriptionRepository.findBySubscribedTrueAndOneDayBeforeTrueAndEvent_StartDatetimeBetween(
                now.plusDays(1).minusMinutes(2),
                now.plusDays(1).plusMinutes(2)
        )).thenReturn(List.of());
        when(subscriptionRepository.findBySubscribedTrueAndOneHourBeforeTrueAndEvent_StartDatetimeBetween(
                now.plusHours(1).minusMinutes(2),
                now.plusHours(1).plusMinutes(2)
        )).thenReturn(List.of(subscription));
        when(notificationRepository.existsByRecipientUserIdAndSourceEventTypeAndSourceAggregateId(
                userId,
                "EVENT_REMINDER_1_HOUR",
                eventId
        )).thenReturn(false);

        service.sendDueReminders(now);

        ArgumentCaptor<NotificationMessage> captor = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(notificationSender).send(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getSourceEventType())
                .isEqualTo("EVENT_REMINDER_1_HOUR");
    }

    @Test
    @DisplayName("existing reminder notification prevents duplicate send")
    void sendDueReminders_SkipsDuplicateReminder() {
        service = new EventReminderNotificationService(subscriptionRepository, notificationRepository, notificationSender, clock);
        UUID eventId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now(clock);
        EventEntity event = EventEntity.builder()
                .id(eventId)
                .title("Morning doubles")
                .status(EventStatus.OPEN_REGISTRATION)
                .startDatetime(now.plusHours(1))
                .build();
        EventNotificationSubscriptionEntity subscription = EventNotificationSubscriptionEntity.builder()
                .event(event)
                .user(UserEntity.builder().id(userId).build())
                .subscribed(true)
                .oneHourBefore(true)
                .build();
        when(subscriptionRepository.findBySubscribedTrueAndOneDayBeforeTrueAndEvent_StartDatetimeBetween(
                now.plusDays(1).minusMinutes(2),
                now.plusDays(1).plusMinutes(2)
        )).thenReturn(List.of());
        when(subscriptionRepository.findBySubscribedTrueAndOneHourBeforeTrueAndEvent_StartDatetimeBetween(
                now.plusHours(1).minusMinutes(2),
                now.plusHours(1).plusMinutes(2)
        )).thenReturn(List.of(subscription));
        when(notificationRepository.existsByRecipientUserIdAndSourceEventTypeAndSourceAggregateId(
                userId,
                "EVENT_REMINDER_1_HOUR",
                eventId
        )).thenReturn(true);

        service.sendDueReminders(now);

        verify(notificationSender, never()).send(org.mockito.ArgumentMatchers.any());
    }
}

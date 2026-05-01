package com.badmintonclub.modules.event.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.common.request.event.EventNotificationSubscriptionRequest;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.entity.EventNotificationSubscriptionEntity;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventNotificationSubscriptionRepository;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventRepository;

@ExtendWith(MockitoExtension.class)
class EventNotificationSubscriptionServiceTest {

    @Mock
    private EventNotificationSubscriptionRepository subscriptionRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUserFacade currentUserFacade;

    @InjectMocks
    private EventNotificationSubscriptionService service;

    @Test
    @DisplayName("missing subscription record is not interpreted as subscribed")
    void getSubscription_MissingRecordReturnsNull() {
        UUID eventId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        EventEntity event = EventEntity.builder().id(eventId).build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(subscriptionRepository.findByEventIdAndUserId(eventId, userId)).thenReturn(Optional.empty());

        assertThat(service.getSubscription(eventId)).isNull();
    }

    @Test
    @DisplayName("unsubscribe persists inactive state without resetting notification options")
    void deleteSubscription_PreservesOptionsAndMarksInactive() {
        UUID eventId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        EventEntity event = EventEntity.builder().id(eventId).build();
        EventNotificationSubscriptionEntity existing = EventNotificationSubscriptionEntity.builder()
                .id(UUID.randomUUID())
                .event(event)
                .user(UserEntity.builder().id(userId).build())
                .oneDayBefore(false)
                .oneHourBefore(false)
                .registrationOpens(false)
                .eventChanges(false)
                .slotAvailable(false)
                .subscribed(true)
                .build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).build()));
        when(subscriptionRepository.findByEventIdAndUserId(eventId, userId)).thenReturn(Optional.of(existing));
        when(subscriptionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.deleteSubscription(eventId);

        ArgumentCaptor<EventNotificationSubscriptionEntity> captor =
                ArgumentCaptor.forClass(EventNotificationSubscriptionEntity.class);
        verify(subscriptionRepository).save(captor.capture());
        EventNotificationSubscriptionEntity saved = captor.getValue();
        assertThat(saved.getSubscribed()).isFalse();
        assertThat(saved.getOneDayBefore()).isFalse();
        assertThat(saved.getOneHourBefore()).isFalse();
        assertThat(saved.getEventChanges()).isFalse();
        assertThat(saved.getSlotAvailable()).isFalse();
    }

    @Test
    @DisplayName("saving disabled notification options does not merge defaults back on")
    void saveSubscription_PreservesExplicitFalseOptions() {
        UUID eventId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        EventEntity event = EventEntity.builder().id(eventId).build();
        EventNotificationSubscriptionEntity existing = EventNotificationSubscriptionEntity.builder()
                .id(UUID.randomUUID())
                .event(event)
                .user(UserEntity.builder().id(userId).build())
                .oneDayBefore(true)
                .oneHourBefore(true)
                .eventChanges(true)
                .slotAvailable(true)
                .subscribed(true)
                .build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(userId);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).build()));
        when(subscriptionRepository.findByEventIdAndUserId(eventId, userId)).thenReturn(Optional.of(existing));
        when(subscriptionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.saveSubscription(eventId, new EventNotificationSubscriptionRequest(false, false, false, false, false));

        ArgumentCaptor<EventNotificationSubscriptionEntity> captor =
                ArgumentCaptor.forClass(EventNotificationSubscriptionEntity.class);
        verify(subscriptionRepository).save(captor.capture());
        EventNotificationSubscriptionEntity saved = captor.getValue();
        assertThat(saved.getSubscribed()).isTrue();
        assertThat(saved.getOneDayBefore()).isFalse();
        assertThat(saved.getOneHourBefore()).isFalse();
        assertThat(saved.getRegistrationOpens()).isFalse();
        assertThat(saved.getEventChanges()).isFalse();
        assertThat(saved.getSlotAvailable()).isFalse();
    }
}

package com.badmintonclub.modules.notification.infrastructure;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.notification.domain.NotificationMessage;
import com.badmintonclub.modules.notification.infrastructure.persistence.jpa.UserNotificationRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("DefaultNotificationSender Unit Tests")
class DefaultNotificationSenderTest {

    @Mock
    private UserNotificationRepository userNotificationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private DefaultNotificationSender defaultNotificationSender;

    @Test
    @DisplayName("send should persist notifications when preferences allow them")
    void send_WithEnabledPreferences_SavesNotification() {
        UUID recipientUserId = UUID.randomUUID();
        when(userRepository.findById(recipientUserId)).thenReturn(Optional.of(
            UserEntity.builder()
                .id(recipientUserId)
                .inAppNotificationsEnabled(true)
                .bookingUpdatesEnabled(true)
                .clubUpdatesEnabled(true)
                .build()
        ));

        defaultNotificationSender.send(NotificationMessage.builder()
            .channel("IN_APP")
            .recipient(recipientUserId.toString())
            .type("booking")
            .subject("Booking Confirmed")
            .content("Your booking is confirmed.")
            .build());

        verify(userNotificationRepository).save(any());
    }

    @Test
    @DisplayName("send should skip booking notifications when booking updates are disabled")
    void send_WithBookingUpdatesDisabled_SkipsNotification() {
        UUID recipientUserId = UUID.randomUUID();
        when(userRepository.findById(recipientUserId)).thenReturn(Optional.of(
            UserEntity.builder()
                .id(recipientUserId)
                .inAppNotificationsEnabled(true)
                .bookingUpdatesEnabled(false)
                .clubUpdatesEnabled(true)
                .build()
        ));

        defaultNotificationSender.send(NotificationMessage.builder()
            .channel("SYSTEM")
            .recipient(recipientUserId.toString())
            .type("booking")
            .subject("Booking Confirmed")
            .content("Your booking is confirmed.")
            .build());

        verify(userNotificationRepository, never()).save(any());
    }
}

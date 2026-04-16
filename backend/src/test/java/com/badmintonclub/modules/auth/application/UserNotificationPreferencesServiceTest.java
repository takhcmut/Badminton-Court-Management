package com.badmintonclub.modules.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.common.request.auth.UpdateUserNotificationPreferencesRequest;
import com.badmintonclub.common.response.auth.UserNotificationPreferencesResponse;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserNotificationPreferencesService Unit Tests")
class UserNotificationPreferencesServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserNotificationPreferencesService userNotificationPreferencesService;

    @Test
    @DisplayName("updatePreferences should persist notification preference changes")
    void updatePreferences_WithValidRequest_UpdatesUserPreferences() {
        UUID userId = UUID.randomUUID();
        UserEntity user = UserEntity.builder()
            .id(userId)
            .inAppNotificationsEnabled(true)
            .emailNotificationsEnabled(true)
            .bookingUpdatesEnabled(true)
            .clubUpdatesEnabled(true)
            .build();

        UpdateUserNotificationPreferencesRequest request = new UpdateUserNotificationPreferencesRequest();
        request.setInAppNotifications(false);
        request.setEmailNotifications(true);
        request.setBookingUpdates(false);
        request.setClubUpdates(true);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserNotificationPreferencesResponse response = userNotificationPreferencesService.updatePreferences(userId, request);

        assertThat(response.isInAppNotifications()).isFalse();
        assertThat(response.isEmailNotifications()).isTrue();
        assertThat(response.isBookingUpdates()).isFalse();
        assertThat(response.isClubUpdates()).isTrue();
    }
}

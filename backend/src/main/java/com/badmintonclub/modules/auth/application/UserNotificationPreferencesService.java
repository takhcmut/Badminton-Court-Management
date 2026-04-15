package com.badmintonclub.modules.auth.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.auth.UpdateUserNotificationPreferencesRequest;
import com.badmintonclub.common.response.auth.UserNotificationPreferencesResponse;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserNotificationPreferencesService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserNotificationPreferencesResponse getPreferences(UUID userId) {
        return toResponse(getUserOrThrow(userId));
    }

    @Transactional
    public UserNotificationPreferencesResponse updatePreferences(
        UUID userId,
        UpdateUserNotificationPreferencesRequest request
    ) {
        UserEntity user = getUserOrThrow(userId);

        if (request != null) {
            if (request.getInAppNotifications() != null) {
                user.setInAppNotificationsEnabled(request.getInAppNotifications());
            }
            if (request.getEmailNotifications() != null) {
                user.setEmailNotificationsEnabled(request.getEmailNotifications());
            }
            if (request.getBookingUpdates() != null) {
                user.setBookingUpdatesEnabled(request.getBookingUpdates());
            }
            if (request.getClubUpdates() != null) {
                user.setClubUpdatesEnabled(request.getClubUpdates());
            }
        }

        return toResponse(userRepository.save(user));
    }

    private UserEntity getUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("404", "User not found"));
    }

    private UserNotificationPreferencesResponse toResponse(UserEntity user) {
        return UserNotificationPreferencesResponse.builder()
            .inAppNotifications(Boolean.TRUE.equals(user.getInAppNotificationsEnabled()))
            .emailNotifications(Boolean.TRUE.equals(user.getEmailNotificationsEnabled()))
            .bookingUpdates(Boolean.TRUE.equals(user.getBookingUpdatesEnabled()))
            .clubUpdates(Boolean.TRUE.equals(user.getClubUpdatesEnabled()))
            .build();
    }
}

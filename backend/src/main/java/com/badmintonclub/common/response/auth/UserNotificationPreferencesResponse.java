package com.badmintonclub.common.response.auth;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserNotificationPreferencesResponse {
    private boolean inAppNotifications;
    private boolean emailNotifications;
    private boolean bookingUpdates;
    private boolean clubUpdates;
}

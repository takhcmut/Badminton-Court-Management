package com.badmintonclub.common.request.auth;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateUserNotificationPreferencesRequest {
    private Boolean inAppNotifications;
    private Boolean emailNotifications;
    private Boolean bookingUpdates;
    private Boolean clubUpdates;
}

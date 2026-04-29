package com.badmintonclub.common.request.event;

public record EventNotificationSubscriptionRequest(
        Boolean oneDayBefore,
        Boolean oneHourBefore,
        Boolean registrationOpens,
        Boolean eventChanges,
        Boolean slotAvailable
) {
}

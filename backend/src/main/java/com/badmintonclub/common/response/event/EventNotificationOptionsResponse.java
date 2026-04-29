package com.badmintonclub.common.response.event;

public record EventNotificationOptionsResponse(
        Boolean oneDayBefore,
        Boolean oneHourBefore,
        Boolean registrationOpens,
        Boolean eventChanges,
        Boolean slotAvailable
) {
}

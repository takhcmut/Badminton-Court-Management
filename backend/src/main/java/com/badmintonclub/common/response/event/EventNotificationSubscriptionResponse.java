package com.badmintonclub.common.response.event;

import java.time.OffsetDateTime;
import java.util.UUID;

public record EventNotificationSubscriptionResponse(
        UUID id,
        UUID eventId,
        Boolean subscribed,
        EventNotificationOptionsResponse options,
        OffsetDateTime subscribedAt,
        OffsetDateTime updatedAt
) {
}

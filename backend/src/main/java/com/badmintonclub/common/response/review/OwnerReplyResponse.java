package com.badmintonclub.common.response.review;

import java.time.OffsetDateTime;

public record OwnerReplyResponse(
        String attributionLabel,
        String message,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

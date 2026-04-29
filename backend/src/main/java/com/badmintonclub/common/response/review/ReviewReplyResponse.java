package com.badmintonclub.common.response.review;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ReviewReplyResponse(
        UUID id,
        UUID reviewId,
        UUID userId,
        String userName,
        String userAvatarUrl,
        String message,
        Long helpfulCount,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

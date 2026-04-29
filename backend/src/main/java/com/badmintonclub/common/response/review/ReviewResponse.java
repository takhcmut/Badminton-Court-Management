package com.badmintonclub.common.response.review;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ReviewResponse(
        UUID id,
        UUID bookingId,
        UUID courtId,
        String courtName,
        String sessionMeta,
        UUID userId,
        String userName,
        String userAvatarUrl,
        Integer rating,
        ReviewDetailedRatingsResponse detailedRatings,
        List<String> tags,
        String comment,
        List<String> photoUrls,
        Long helpfulCount,
        Boolean helpfulByCurrentUser,
        String status,
        Boolean isPinned,
        OwnerReplyResponse ownerReply,
        List<ReviewReplyResponse> replies,
        Long replyCount,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

package com.badmintonclub.common.response.loyalty;

public record MembershipProgressResponse(
        MembershipTierResponse currentTier,
        MembershipTierResponse nextTier,
        Integer progress,
        Integer xpToNextTier
) {
}

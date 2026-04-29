package com.badmintonclub.common.response.loyalty;

import java.util.List;

public record MembershipResponse(
        Integer totalXp,
        MembershipProgressResponse progress,
        List<MembershipTierResponse> tiers,
        List<XpActivityResponse> activities,
        List<XpActivitySourceResponse> xpSources
) {
}

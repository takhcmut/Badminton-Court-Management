package com.badmintonclub.common.response.loyalty;

import java.util.List;

public record MembershipTierResponse(
        String tier,
        Integer minXp,
        List<String> perks
) {
}

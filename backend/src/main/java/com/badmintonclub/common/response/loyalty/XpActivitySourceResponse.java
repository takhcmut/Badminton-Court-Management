package com.badmintonclub.common.response.loyalty;

public record XpActivitySourceResponse(
        String type,
        String label,
        Integer xp
) {
}

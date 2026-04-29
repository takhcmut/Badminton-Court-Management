package com.badmintonclub.common.response.loyalty;

import java.time.OffsetDateTime;
import java.util.UUID;

public record XpActivityResponse(
        UUID id,
        String type,
        Integer xp,
        String description,
        OffsetDateTime createdAt
) {
}

package com.badmintonclub.common.response.review;

import java.util.Map;

public record RatingSummaryResponse(
        Double average,
        Long total,
        Map<Integer, Long> distribution
) {
}

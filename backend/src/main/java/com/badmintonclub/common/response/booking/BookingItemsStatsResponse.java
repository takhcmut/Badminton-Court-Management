package com.badmintonclub.common.response.booking;

import lombok.Builder;

@Builder
public record BookingItemsStatsResponse(
        int total,
        int pending,
        int active,
        int completed
) {
}
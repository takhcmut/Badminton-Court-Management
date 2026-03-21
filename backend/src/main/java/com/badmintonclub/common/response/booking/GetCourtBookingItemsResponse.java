package com.badmintonclub.common.response.booking;

import java.util.List;
import java.util.UUID;

import lombok.Builder;

@Builder
public record GetCourtBookingItemsResponse(
        UUID courtId,
        String courtName,
        String bookingDate,
        BookingItemsStatsResponse stats,
        List<BookingItemOwnerView> items
) {
}
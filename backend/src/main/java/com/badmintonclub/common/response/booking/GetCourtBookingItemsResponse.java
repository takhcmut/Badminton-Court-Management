package com.badmintonclub.common.response.booking;

import java.util.List;
import java.util.UUID;

import lombok.Builder;

@Builder
public record GetCourtBookingItemsResponse(
        boolean success,
        UUID courtId,
        String courtName,
        List<BookingItemOwnerView> items
) {
}
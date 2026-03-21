package com.badmintonclub.common.response.booking;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import lombok.Builder;

@Builder
public record BookingItemOwnerView(
        UUID bookingItemId,
        UUID bookingOrderId,
        UUID courtId,
        String courtName,

        String customerName,
        Boolean isGuest,
        String guestName,
        String guestPhone,

        Instant startTime,
        Instant endTime,
        BigDecimal price,
        String status,

        UUID approvedBy,
        Instant approvedAt,
        Instant cancelledAt,
        String cancellationReason
) {
}
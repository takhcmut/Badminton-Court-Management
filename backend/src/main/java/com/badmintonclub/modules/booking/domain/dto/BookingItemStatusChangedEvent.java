package com.badmintonclub.modules.booking.domain.dto;


import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;

public record BookingItemStatusChangedEvent(
        UUID itemId,
        UUID bookingOrderId,
        UUID courtId,
        BookingStatus oldStatus,
        BookingStatus newValue,
        UUID actorId,
        OffsetDateTime occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "BOOKING_ITEM_STATUS_CHANGED";
    }

    @Override
    public UUID aggregateId() {
        return itemId;
    }
}
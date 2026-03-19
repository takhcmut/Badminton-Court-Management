package com.badmintonclub.modules.booking.domain.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEvent;

public record BookingOrderCreatedEvent(
        UUID bookingOrderId,
        UUID courtId,
        UUID bookedByUserId,
        OffsetDateTime occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "BOOKING_ORDER_CREATED";
    }

    @Override
    public UUID aggregateId() {
        return bookingOrderId;
    }
}
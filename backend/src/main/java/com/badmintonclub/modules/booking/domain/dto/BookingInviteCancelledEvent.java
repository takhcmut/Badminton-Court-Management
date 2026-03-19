package com.badmintonclub.modules.booking.domain.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEvent;

public record BookingInviteCancelledEvent(
        UUID inviteId,
        UUID bookingOrderId,
        UUID invitedUserId,
        UUID cancelledBy,
        String reason,
        OffsetDateTime occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "BOOKING_INVITE_CANCELLED";
    }

    @Override
    public UUID aggregateId() {
        return inviteId;
    }
}
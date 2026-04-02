package com.badmintonclub.modules.booking.domain.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEvent;

public record BookingInviteRequestedEvent(
        UUID inviteId,
        UUID bookingItemId,
        UUID invitedUserId,
        UUID invitedByUserId,
        OffsetDateTime occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "BOOKING_INVITE_REQUESTED";
    }

    @Override
    public UUID aggregateId() {
        return inviteId;
    }
}
package com.badmintonclub.modules.booking.domain.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEvent;

public record BookingInviteDeclinedEvent(
        UUID inviteId,
        UUID bookingItemId,
        UUID invitedUserId,
        OffsetDateTime occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "BOOKING_INVITE_DECLINED";
    }

    @Override
    public UUID aggregateId() {
        return inviteId;
    }
}
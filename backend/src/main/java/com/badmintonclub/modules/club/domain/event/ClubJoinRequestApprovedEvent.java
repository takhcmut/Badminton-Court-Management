package com.badmintonclub.modules.club.domain.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEvent;

public record ClubJoinRequestApprovedEvent(
    UUID joinRequestId,
    UUID clubId,
    String clubName,
    UUID requesterUserId,
    UUID reviewerUserId,
    OffsetDateTime occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "CLUB_JOIN_REQUEST_APPROVED";
    }

    @Override
    public UUID aggregateId() {
        return joinRequestId;
    }
}

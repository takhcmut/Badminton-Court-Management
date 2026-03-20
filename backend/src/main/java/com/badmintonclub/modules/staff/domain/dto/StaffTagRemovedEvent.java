package com.badmintonclub.modules.staff.domain.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEvent;

public record StaffTagRemovedEvent(
        UUID assignmentId,
        UUID tagId,
        UUID courtId,
        UUID userId,
        UUID removedBy,
        OffsetDateTime occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "STAFF_TAG_REMOVED";
    }

    @Override
    public UUID aggregateId() {
        return assignmentId;
    }
}
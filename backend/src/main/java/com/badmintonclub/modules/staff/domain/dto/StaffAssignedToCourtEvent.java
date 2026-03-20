package com.badmintonclub.modules.staff.domain.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEvent;

public record StaffAssignedToCourtEvent(
        UUID assignmentId,
        UUID courtId,
        UUID userId,
        UUID assignedBy,
        OffsetDateTime occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "STAFF_ASSIGNED_TO_COURT";
    }

    @Override
    public UUID aggregateId() {
        return assignmentId;
    }
}
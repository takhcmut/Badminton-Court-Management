package com.badmintonclub.modules.staff.domain.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEvent;

public record StaffUnassignedFromCourtEvent(
        UUID assignmentId,
        UUID courtId,
        UUID userId,
        UUID deactivatedBy,
        OffsetDateTime occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "STAFF_UNASSIGNED_FROM_COURT";
    }

    @Override
    public UUID aggregateId() {
        return assignmentId;
    }
}
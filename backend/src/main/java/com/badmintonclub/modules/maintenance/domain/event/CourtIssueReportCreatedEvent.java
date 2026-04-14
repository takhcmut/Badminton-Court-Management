package com.badmintonclub.modules.maintenance.domain.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.badmintonclub.common.event.DomainEvent;
import com.badmintonclub.modules.maintenance.domain.model.CourtIssueSeverity;

public record CourtIssueReportCreatedEvent(
    UUID reportId,
    UUID courtId,
    String courtName,
    UUID ownerUserId,
    UUID reporterUserId,
    CourtIssueSeverity severity,
    OffsetDateTime occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "COURT_ISSUE_REPORT_CREATED";
    }

    @Override
    public UUID aggregateId() {
        return reportId;
    }
}

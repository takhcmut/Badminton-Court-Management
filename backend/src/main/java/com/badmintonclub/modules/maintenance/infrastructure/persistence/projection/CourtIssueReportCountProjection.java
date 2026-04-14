package com.badmintonclub.modules.maintenance.infrastructure.persistence.projection;

import java.util.UUID;

public interface CourtIssueReportCountProjection {
    UUID getCourtId();
    long getReportCount();
}

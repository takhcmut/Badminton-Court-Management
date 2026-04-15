package com.badmintonclub.common.response.maintenance;

import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OwnerCourtIssueReportsResponse {
    private UUID courtId;
    private String courtName;
    private CourtIssueReportSummaryResponse summary;
    private List<CourtIssueReportResponse> items;
}

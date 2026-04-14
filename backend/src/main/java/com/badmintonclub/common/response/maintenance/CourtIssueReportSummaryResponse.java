package com.badmintonclub.common.response.maintenance;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CourtIssueReportSummaryResponse {
    private long totalReports;
    private long pending;
    private long inReview;
    private long resolved;
}

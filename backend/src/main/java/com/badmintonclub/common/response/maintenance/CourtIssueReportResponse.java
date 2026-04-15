package com.badmintonclub.common.response.maintenance;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CourtIssueReportResponse {
    private UUID id;
    private UUID courtId;
    private String courtName;
    private UUID reporterUserId;
    private String reporterName;
    private String reporterEmail;
    private String reporterPhone;
    private String issueType;
    private String severity;
    private String status;
    private String description;
    private List<String> photoUrls;
    private OffsetDateTime createdAt;
    private OffsetDateTime resolvedAt;
}

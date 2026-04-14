package com.badmintonclub.common.request.maintenance;

import com.badmintonclub.modules.maintenance.domain.model.CourtIssueReportAction;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateCourtIssueReportStatusRequest {

    @NotNull(message = "Action is required")
    private CourtIssueReportAction action;
}

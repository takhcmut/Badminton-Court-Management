package com.badmintonclub.modules.maintenance.api;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.request.maintenance.CreateCourtIssueReportRequest;
import com.badmintonclub.common.request.maintenance.UpdateCourtIssueReportStatusRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.maintenance.CourtIssueReportResponse;
import com.badmintonclub.common.response.maintenance.OwnerCourtIssueReportsResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.maintenance.application.CourtIssueReportService;
import com.badmintonclub.modules.maintenance.domain.model.CourtIssueReportStatus;
import com.badmintonclub.modules.maintenance.domain.model.CourtIssueSeverity;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/court-issue-reports")
@RequiredArgsConstructor
@Validated
public class CourtIssueReportController {

    private final CourtIssueReportService courtIssueReportService;
    private final CurrentUserFacade currentUserFacade;

    @PostMapping
    public ResponseEntity<ApiResponse<CourtIssueReportResponse>> createReport(
            @Valid @RequestBody CreateCourtIssueReportRequest request
    ) {
        CourtIssueReportResponse details = courtIssueReportService.createReport(
            currentUserFacade.getCurrentUserId(),
            request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse.<CourtIssueReportResponse>builder()
                .code(HttpStatus.CREATED.toString())
                .status(HttpStatus.CREATED)
                .details(details)
                .build()
        );
    }

    @GetMapping("/owner")
    public ApiResponse<OwnerCourtIssueReportsResponse> getOwnerReports(
            @ModelAttribute OwnerCourtIssueReportsQuery query
    ) {
        OwnerCourtIssueReportsResponse details = courtIssueReportService.getOwnerReports(
            currentUserFacade.getCurrentUserId(),
            query.getCourtId(),
            query.getStatus(),
            query.getSeverity()
        );

        return ApiResponse.<OwnerCourtIssueReportsResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(details)
            .build();
    }

    @PatchMapping("/{reportId}/status")
    public ApiResponse<CourtIssueReportResponse> updateStatus(
            @PathVariable UUID reportId,
            @Valid @RequestBody UpdateCourtIssueReportStatusRequest request
    ) {
        CourtIssueReportResponse details = courtIssueReportService.updateStatus(
            currentUserFacade.getCurrentUserId(),
            reportId,
            request
        );

        return ApiResponse.<CourtIssueReportResponse>builder()
            .code(HttpStatus.OK.toString())
            .status(HttpStatus.OK)
            .details(details)
            .build();
    }

    @lombok.Getter
    @lombok.Setter
    public static class OwnerCourtIssueReportsQuery {
        private UUID courtId;
        private CourtIssueReportStatus status;
        private CourtIssueSeverity severity;
    }
}

package com.badmintonclub.modules.maintenance.application;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.maintenance.CreateCourtIssueReportRequest;
import com.badmintonclub.common.request.maintenance.UpdateCourtIssueReportStatusRequest;
import com.badmintonclub.common.response.maintenance.CourtIssueReportResponse;
import com.badmintonclub.common.response.maintenance.CourtIssueReportSummaryResponse;
import com.badmintonclub.common.response.maintenance.OwnerCourtIssueReportsResponse;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.maintenance.domain.model.CourtIssueReportAction;
import com.badmintonclub.modules.maintenance.domain.model.CourtIssueReportStatus;
import com.badmintonclub.modules.maintenance.domain.model.CourtIssueSeverity;
import com.badmintonclub.modules.maintenance.domain.event.CourtIssueReportCreatedEvent;
import com.badmintonclub.modules.maintenance.infrastructure.persistence.entity.CourtIssueReportEntity;
import com.badmintonclub.modules.maintenance.infrastructure.persistence.jpa.CourtIssueReportRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CourtIssueReportService {

    private final CourtIssueReportRepository courtIssueReportRepository;
    private final CourtRepository courtRepository;
    private final UserRepository userRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public CourtIssueReportResponse createReport(UUID reporterUserId, CreateCourtIssueReportRequest request) {
        Court court = courtRepository.findById(request.getCourtId())
            .orElseThrow(() -> new NotFoundException("404", "Court not found with id: " + request.getCourtId()));

        if (court.getDeletedAt() != null) {
            throw new NotFoundException("404", "Court not found with id: " + request.getCourtId());
        }

        UserEntity reporter = userRepository.findById(reporterUserId)
            .orElseThrow(() -> new NotFoundException("404", "Reporter not found with id: " + reporterUserId));

        CourtIssueReportEntity entity = CourtIssueReportEntity.builder()
            .courtId(court.getId())
            .ownerUserId(court.getOwnerUserId())
            .reporterUserId(reporterUserId)
            .issueType(trimToNull(request.getIssueType()))
            .severity(request.getSeverity())
            .status(CourtIssueReportStatus.PENDING)
            .description(trimToNull(request.getDescription()))
            .photoUrls(sanitizePhotoUrls(request.getPhotoUrls()))
            .build();

        CourtIssueReportEntity saved = courtIssueReportRepository.save(entity);
        saved.setCourt(court);
        saved.setReporter(reporter);

        domainEventBus.publish(new CourtIssueReportCreatedEvent(
            saved.getId(),
            court.getId(),
            court.getName(),
            court.getOwnerUserId(),
            reporterUserId,
            saved.getSeverity(),
            java.time.OffsetDateTime.now()
        ));

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public OwnerCourtIssueReportsResponse getOwnerReports(
            UUID ownerUserId,
            UUID courtId,
            CourtIssueReportStatus status,
            CourtIssueSeverity severity
    ) {
        String courtName = null;
        if (courtId != null) {
            Court court = courtRepository.findById(courtId)
                .orElseThrow(() -> new NotFoundException("404", "Court not found with id: " + courtId));

            if (!ownerUserId.equals(court.getOwnerUserId())) {
                throw new ForbiddenException("403", "You do not own this court");
            }

            courtName = court.getName();
        }

        List<CourtIssueReportEntity> reports = courtIssueReportRepository.findOwnerReports(
            ownerUserId,
            courtId,
            status,
            severity
        );

        List<CourtIssueReportResponse> items = reports.stream()
            .map(this::toResponse)
            .toList();

        return OwnerCourtIssueReportsResponse.builder()
            .courtId(courtId)
            .courtName(courtName)
            .summary(toSummary(reports))
            .items(items)
            .build();
    }

    @Transactional
    public CourtIssueReportResponse updateStatus(
            UUID ownerUserId,
            UUID reportId,
            UpdateCourtIssueReportStatusRequest request
    ) {
        CourtIssueReportEntity report = courtIssueReportRepository.findById(reportId)
            .orElseThrow(() -> new NotFoundException("404", "Report not found with id: " + reportId));

        if (!ownerUserId.equals(report.getOwnerUserId())) {
            throw new ForbiddenException("403", "You do not have access to update this report");
        }

        CourtIssueReportAction action = request.getAction();
        if (action == null) {
            throw new BadRequestException("400", "Action is required");
        }

        switch (action) {
            case START_REVIEW -> startReview(report);
            case RESOLVE -> resolve(report);
            default -> throw new BadRequestException("400", "Unsupported action");
        }

        CourtIssueReportEntity saved = courtIssueReportRepository.save(report);
        if (saved.getCourt() == null) {
            saved.setCourt(courtRepository.findById(saved.getCourtId()).orElse(null));
        }
        if (saved.getReporter() == null) {
            saved.setReporter(userRepository.findById(saved.getReporterUserId()).orElse(null));
        }
        return toResponse(saved);
    }

    private void startReview(CourtIssueReportEntity report) {
        if (report.getStatus() != CourtIssueReportStatus.PENDING) {
            throw new BadRequestException("400", "Only pending reports can start review");
        }

        report.setStatus(CourtIssueReportStatus.IN_REVIEW);
    }

    private void resolve(CourtIssueReportEntity report) {
        if (report.getStatus() != CourtIssueReportStatus.IN_REVIEW) {
            throw new BadRequestException("400", "Only in-review reports can be resolved");
        }

        report.setStatus(CourtIssueReportStatus.RESOLVED);
        report.setResolvedAt(java.time.OffsetDateTime.now());
    }

    private CourtIssueReportSummaryResponse toSummary(List<CourtIssueReportEntity> reports) {
        long pending = reports.stream()
            .filter(report -> report.getStatus() == CourtIssueReportStatus.PENDING)
            .count();
        long inReview = reports.stream()
            .filter(report -> report.getStatus() == CourtIssueReportStatus.IN_REVIEW)
            .count();
        long resolved = reports.stream()
            .filter(report -> report.getStatus() == CourtIssueReportStatus.RESOLVED)
            .count();

        return CourtIssueReportSummaryResponse.builder()
            .totalReports(reports.size())
            .pending(pending)
            .inReview(inReview)
            .resolved(resolved)
            .build();
    }

    private CourtIssueReportResponse toResponse(CourtIssueReportEntity report) {
        String reporterName = report.getReporter() != null
            ? trimToNull(report.getReporter().getFullName())
            : null;
        String reporterEmail = report.getReporter() != null
            ? trimToNull(report.getReporter().getEmail())
            : null;
        String reporterPhone = report.getReporter() != null
            ? trimToNull(report.getReporter().getPhone())
            : null;

        return CourtIssueReportResponse.builder()
            .id(report.getId())
            .courtId(report.getCourtId())
            .courtName(report.getCourt() != null ? report.getCourt().getName() : null)
            .reporterUserId(report.getReporterUserId())
            .reporterName(reporterName != null ? reporterName : reporterEmail)
            .reporterEmail(reporterEmail)
            .reporterPhone(reporterPhone)
            .issueType(report.getIssueType())
            .severity(report.getSeverity() != null ? report.getSeverity().name() : null)
            .status(report.getStatus() != null ? report.getStatus().name() : null)
            .description(report.getDescription())
            .photoUrls(report.getPhotoUrls() == null ? List.of() : List.copyOf(report.getPhotoUrls()))
            .createdAt(report.getCreatedAt())
            .resolvedAt(report.getResolvedAt())
            .build();
    }

    private List<String> sanitizePhotoUrls(List<String> photoUrls) {
        if (photoUrls == null || photoUrls.isEmpty()) {
            return Collections.emptyList();
        }

        return photoUrls.stream()
            .map(this::trimToNull)
            .filter(Objects::nonNull)
            .toList();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

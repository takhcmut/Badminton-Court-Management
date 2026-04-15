package com.badmintonclub.modules.maintenance.infrastructure.persistence.jpa;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.maintenance.domain.model.CourtIssueReportStatus;
import com.badmintonclub.modules.maintenance.domain.model.CourtIssueSeverity;
import com.badmintonclub.modules.maintenance.infrastructure.persistence.entity.CourtIssueReportEntity;
import com.badmintonclub.modules.maintenance.infrastructure.persistence.projection.CourtIssueReportCountProjection;

public interface CourtIssueReportRepository extends JpaRepository<CourtIssueReportEntity, UUID> {

    @Query("""
        select distinct report
        from CourtIssueReportEntity report
        join fetch report.court court
        join fetch report.reporter reporter
        where report.ownerUserId = :ownerUserId
          and (:courtId is null or report.courtId = :courtId)
          and (:status is null or report.status = :status)
          and (:severity is null or report.severity = :severity)
        order by report.createdAt desc
    """)
    List<CourtIssueReportEntity> findOwnerReports(
            @Param("ownerUserId") UUID ownerUserId,
            @Param("courtId") UUID courtId,
            @Param("status") CourtIssueReportStatus status,
            @Param("severity") CourtIssueSeverity severity
    );

    long countByOwnerUserId(UUID ownerUserId);

    @Query("""
        select report.courtId as courtId, count(report.id) as reportCount
        from CourtIssueReportEntity report
        where report.ownerUserId = :ownerUserId
          and report.courtId in :courtIds
        group by report.courtId
    """)
    List<CourtIssueReportCountProjection> countGroupedByCourtIds(
            @Param("ownerUserId") UUID ownerUserId,
            @Param("courtIds") List<UUID> courtIds
    );
}

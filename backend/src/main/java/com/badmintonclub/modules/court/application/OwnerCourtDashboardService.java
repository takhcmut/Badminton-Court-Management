package com.badmintonclub.modules.court.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.response.OwnerCourtDashboardSummaryResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.projection.OwnerCourtBookingMetricsProjection;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.maintenance.infrastructure.persistence.jpa.CourtIssueReportRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OwnerCourtDashboardService {

    private final CourtRepository courtRepository;
    private final BookingItemRepository bookingItemRepository;
    private final CourtIssueReportRepository courtIssueReportRepository;
    private final CurrentUserFacade currentUserFacade;

    public OwnerCourtDashboardSummaryResponse getMySummary() {
        UUID ownerUserId = currentUserFacade.getCurrentUserId();
        List<OwnerCourtBookingMetricsProjection> metrics = bookingItemRepository.findOwnerCourtMetrics(ownerUserId);

        long activeBookings = metrics.stream()
            .map(OwnerCourtBookingMetricsProjection::getActiveBookingCount)
            .filter(java.util.Objects::nonNull)
            .mapToLong(Long::longValue)
            .sum();

        BigDecimal totalRevenue = metrics.stream()
            .map(OwnerCourtBookingMetricsProjection::getTotalRevenue)
            .filter(java.util.Objects::nonNull)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return OwnerCourtDashboardSummaryResponse.builder()
            .totalCourts(courtRepository.countByOwnerUserIdAndDeletedAtIsNull(ownerUserId))
            .activeBookings(activeBookings)
            .totalRevenue(totalRevenue)
            .totalReports(courtIssueReportRepository.countByOwnerUserId(ownerUserId))
            .build();
    }
}

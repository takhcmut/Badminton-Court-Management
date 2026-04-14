package com.badmintonclub.common.response;

import java.math.BigDecimal;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OwnerCourtDashboardSummaryResponse {
    private long totalCourts;
    private long activeBookings;
    private BigDecimal totalRevenue;
    private long totalReports;
}

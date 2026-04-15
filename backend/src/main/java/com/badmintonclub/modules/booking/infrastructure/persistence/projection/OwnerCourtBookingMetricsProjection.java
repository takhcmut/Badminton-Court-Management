package com.badmintonclub.modules.booking.infrastructure.persistence.projection;

import java.math.BigDecimal;
import java.util.UUID;

public interface OwnerCourtBookingMetricsProjection {
    UUID getCourtId();
    Long getActiveBookingCount();
    BigDecimal getTotalRevenue();
}

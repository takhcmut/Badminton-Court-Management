package com.badmintonclub.modules.booking.infrastructure.persistence.projection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface BookingItemOwnerProjection {
    UUID getItemId();
    UUID getBookingOrderId();
    UUID getCourtId();
    String getCourtName();

    String getCustomerName();
    Boolean getIsGuest();
    String getGuestName();
    String getGuestPhone();

    Instant getStartTime();
    Instant getEndTime();

    BigDecimal getPrice();
    String getStatus();

    UUID getApprovedBy();
    Instant getApprovedAt();
    Instant getCancelledAt();
    String getCancellationReason();
}
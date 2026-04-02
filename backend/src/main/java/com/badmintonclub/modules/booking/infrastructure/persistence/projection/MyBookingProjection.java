package com.badmintonclub.modules.booking.infrastructure.persistence.projection;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public interface MyBookingProjection {
    UUID getBookingItemId();
    UUID getBookingOrderId();
    UUID getCourtId();
    String getVenueName();
    String getCourtName();
    String getStatus();
    String getPaymentStatus();
    OffsetDateTime getStartTime();
    OffsetDateTime getEndTime();
    BigDecimal getTotalPrice();
    BigDecimal getShareAmount();
    Long getParticipantCount();
    Long getPendingInviteCount();
    Integer getTargetPlayerCount();
    Boolean getPlayerCountLocked();
    OffsetDateTime getApprovedAt();
    Boolean getBookedByRepresentative();
    Boolean getIsRepresentative();
    String getDepositPaymentUrl();
}

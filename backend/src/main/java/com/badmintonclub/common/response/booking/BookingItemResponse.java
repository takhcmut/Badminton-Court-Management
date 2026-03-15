package com.badmintonclub.common.response.booking;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BookingItemResponse {
    private UUID id;
    private UUID courtId;
    private String courtName;
    private OffsetDateTime startTime;
    private OffsetDateTime endTime;
    private BigDecimal price;
}
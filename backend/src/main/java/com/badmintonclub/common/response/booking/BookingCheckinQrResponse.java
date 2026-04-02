package com.badmintonclub.common.response.booking;

import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class BookingCheckinQrResponse {
    private UUID bookingItemId;
    private String bookingCode;
    private String token;
    private OffsetDateTime expiredAt;
}
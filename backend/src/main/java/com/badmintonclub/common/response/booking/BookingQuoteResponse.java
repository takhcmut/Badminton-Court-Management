package com.badmintonclub.common.response.booking;

import java.math.BigDecimal;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BookingQuoteResponse {
    private BigDecimal originalTotal;
    private Integer discountPercent;
    private BigDecimal discountAmount;
    private BigDecimal discountedTotal;
    private BigDecimal depositAmount;
}

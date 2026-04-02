package com.badmintonclub.common.response.booking;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CheckoutSettlementResponse {
    private long finalAmount;
    private long prepaidAmount;
    private long refundAmount;
    private long remainingAmount;
    private String settlementStatus;
    private String paymentUrl;
}
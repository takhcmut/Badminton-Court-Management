package com.badmintonclub.common.response.payment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateDepositPaymentResponse {
    private UUID bookingItemId;
    private BigDecimal depositAmount;
    private String paymentUrl;
    private String txnRef;
    private OffsetDateTime expiredAt;
}
package com.badmintonclub.common.request.payment;

import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateDepositPaymentRequest {
    private UUID bookingItemId;
    private UUID userId;
}
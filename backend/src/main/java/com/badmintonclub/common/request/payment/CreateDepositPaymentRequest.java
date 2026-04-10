package com.badmintonclub.common.request.payment;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class CreateDepositPaymentRequest {
    private UUID bookingItemId;
    private UUID userId;
}
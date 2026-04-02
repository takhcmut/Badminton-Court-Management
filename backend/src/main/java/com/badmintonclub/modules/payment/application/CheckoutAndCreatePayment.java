package com.badmintonclub.modules.payment.application;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.response.booking.CheckoutSettlementResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CheckoutAndCreatePayment {

    private final SettleCheckoutPayment settleCheckoutPayment;

    public CheckoutSettlementResponse execute(UUID bookingItemId, long finalAmount, String clientIp) {
        return settleCheckoutPayment.execute(bookingItemId, finalAmount, clientIp);
    }
}
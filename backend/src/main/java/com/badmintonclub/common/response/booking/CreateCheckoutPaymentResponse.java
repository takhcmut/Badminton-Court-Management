package com.badmintonclub.common.response.booking;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class CreateCheckoutPaymentResponse {
    private String paymentUrl;
}
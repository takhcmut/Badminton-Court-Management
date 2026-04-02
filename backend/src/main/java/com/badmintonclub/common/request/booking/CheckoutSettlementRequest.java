package com.badmintonclub.common.request.booking;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CheckoutSettlementRequest {

    @NotNull
    @Min(0)
    private Long finalAmount;
}
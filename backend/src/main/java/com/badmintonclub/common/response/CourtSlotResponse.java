package com.badmintonclub.common.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
public class CourtSlotResponse {
    private String id;
    private String time;
    private String endTime;
    private BigDecimal price;
    private String status;
    private Boolean bookedByCurrentUser;
}
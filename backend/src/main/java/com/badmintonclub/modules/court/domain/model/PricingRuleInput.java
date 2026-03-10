package com.badmintonclub.modules.court.domain.model;

import java.math.BigDecimal;
import java.time.LocalTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class PricingRuleInput {
    private Short dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal pricePerHour;
}
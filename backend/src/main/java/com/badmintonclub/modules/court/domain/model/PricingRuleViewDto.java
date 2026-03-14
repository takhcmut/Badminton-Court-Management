package com.badmintonclub.modules.court.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PricingRuleViewDto {
    private UUID id;
    private String name;
    private String startTime;
    private String endTime;
    private BigDecimal multiplier;
    private BigDecimal pricePerHour;
    private List<String> activeDays;
}
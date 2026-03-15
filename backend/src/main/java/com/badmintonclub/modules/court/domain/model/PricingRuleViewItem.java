package com.badmintonclub.modules.court.domain.model;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class PricingRuleViewItem {
    private UUID id;
    private String name;
    private String startTime;
    private String endTime;
    private BigDecimal multiplier;

    @Builder.Default
    private List<String> activeDays = new ArrayList<>();
}
package com.badmintonclub.common.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.badmintonclub.modules.court.domain.model.PricingRuleViewItem;
import com.badmintonclub.modules.court.domain.model.SchedulePreviewItem;

@Data
@Builder
public class CourtPricingDetailResponse {
    private UUID courtId;
    private String courtName;
    private String role;
    private BigDecimal basePrice;
    private String openingTime;
    private String closingTime;

    @Builder.Default
    private List<PricingRuleViewItem> pricingRules = new ArrayList<>();

    @Builder.Default
    private List<SchedulePreviewItem> schedulePreview = new ArrayList<>();
}
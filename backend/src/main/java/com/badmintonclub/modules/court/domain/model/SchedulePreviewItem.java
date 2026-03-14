package com.badmintonclub.modules.court.domain.model;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class SchedulePreviewItem {
    private String time;
    private String status;
    private BigDecimal price;
}
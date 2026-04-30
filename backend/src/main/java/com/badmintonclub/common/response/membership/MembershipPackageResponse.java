package com.badmintonclub.common.response.membership;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MembershipPackageResponse {
    private UUID id;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer durationDays;
    private Integer discountPercent;
    private Boolean active;
    private OffsetDateTime createdAt;
}

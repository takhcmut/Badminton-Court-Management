package com.badmintonclub.common.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court.CourtStatus;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourtResponse {

    private UUID id;
    private UUID ownerUserId;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private BigDecimal hourlyRate;
    private Boolean isPublic;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime deletedAt;
    private String name;
    private String coverPhotoUrl;
    private String addressLine;
    private String ward;
    private String wardCode;
    private String district;
    private String districtCode;
    private String city;
    private String provinceCode;
    private BigDecimal minPricePerHour;
    private BigDecimal maxPricePerHour;
    private Boolean hasPricingRules;
    private String openTime;
    private String closeTime;
    private CourtStatus status;
    private Map<String, Object> amenities;
    private Integer amenitiesCount;
    private Double rating;
    private Long totalReviews;
    private Long activeBookingCount;
    private BigDecimal totalRevenue;
    private Long reportCount;
    private String schedulesJson;
    private String pricingRulesJson;
}

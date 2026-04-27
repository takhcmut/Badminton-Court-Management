package com.badmintonclub.common.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@Builder
public class CourtDetailResponse {
    private UUID id;
    private UUID ownerUserId;
    private String name;

    private String addressLine;
    private String ward;
    private String wardCode;
    private String district;
    private String districtCode;
    private String city;
    private String provinceCode;
    private String fullAddress;

    private BigDecimal latitude;
    private BigDecimal longitude;

    private BigDecimal hourlyRate;
    private BigDecimal basePrice;

    @Builder.Default
    private Map<String, Object> amenities = new HashMap<>();

    @Builder.Default
    private List<String> photos = new ArrayList<>();

    private String imageUrl;

    private String status;
    private Boolean isPublic;

    private String openTime;
    private String closeTime;

    private Double averageRating;
    private Long reviewCount;
}

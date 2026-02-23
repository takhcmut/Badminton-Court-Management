package com.badmintonclub.common.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourtOwnerViewResponse {

    private UUID id;
    private String name;
    private String addressLine;
    private BigDecimal hourlyRate;

    private String openTime;
    private String closeTime;

    private Map<String, Object> amenities;   
    private Integer amenitiesCount;

    private Double rating;
    private Long totalReviews;
}
package com.badmintonclub.common.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court.CourtStatus;

import lombok.Data;

@Data
public class CourtResponse {
    private UUID id;

    private UUID ownerUserId;

    private String name;

    private String addressLine;

    private String ward;

    private String district;

    private String city;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private BigDecimal hourlyRate = BigDecimal.ZERO;

    /**
     * PostgreSQL JSONB mapping (Hibernate 6+)
     */
    private Map<String, Object> amenities = new HashMap<>();

    private Boolean isPublic = true;

    private CourtStatus status = CourtStatus.ACTIVE;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    private OffsetDateTime deletedAt;
}

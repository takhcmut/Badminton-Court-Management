package com.badmintonclub.modules.court.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.*;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.badmintonclub.modules.court.domain.model.CourtScheduleInput;
import com.badmintonclub.modules.court.domain.model.PricingRuleInput;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "courts", schema = "app")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Court {

    @Id
    @GeneratedValue
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "owner_user_id", nullable = false, columnDefinition = "uuid")
    private UUID ownerUserId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "address_line", nullable = false, length = 255)
    private String addressLine;

    @Column(length = 120)
    private String ward;

    @Column(name = "ward_code", length = 40)
    private String wardCode;

    @Column(length = 120)
    private String district;

    @Column(name = "district_code", length = 40)
    private String districtCode;

    @Column(length = 120)
    private String city;

    @Column(name = "province_code", length = 40)
    private String provinceCode;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "hourly_rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal hourlyRate = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> amenities = new HashMap<>();

    @Column(name = "is_public", nullable = false)
    private Boolean isPublic = true;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", columnDefinition = "app.court_status", nullable = false)
    private CourtStatus status = CourtStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    @OneToMany(mappedBy = "court", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    @JsonIgnore
    private List<CourtPhoto> courtPhotos = new ArrayList<>();

    @Transient
    private List<String> photos;

    @Transient
    private CourtScheduleInput schedule;

    @Transient
    private List<PricingRuleInput> pricingRules = new ArrayList<>();

    @JsonIgnore
    public LocalTime getOpenTime() {
        return schedule != null ? schedule.getOpenTime() : null;
    }

    @JsonIgnore
    public LocalTime getCloseTime() {
        return schedule != null ? schedule.getCloseTime() : null;
    }

    @PrePersist
    public void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }

    public enum CourtStatus {
        ACTIVE,
        INACTIVE,
        MAINTENANCE
    }
}

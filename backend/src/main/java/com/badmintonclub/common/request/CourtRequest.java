package com.badmintonclub.common.request;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court.CourtStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CourtRequest {

    @NotNull(message = "Owner user id is required")
    private UUID ownerUserId;

    @NotBlank(message = "Court name is required")
    @Size(max = 200, message = "Court name must be <= 200 characters")
    private String name;

    @NotBlank(message = "Address line is required")
    @Size(max = 255, message = "Address line must be <= 255 characters")
    private String addressLine;

    @Size(max = 120, message = "Ward must be <= 120 characters")
    private String ward;

    @Size(max = 40, message = "Ward code must be <= 40 characters")
    private String wardCode;

    @Size(max = 120, message = "District must be <= 120 characters")
    private String district;

    @Size(max = 40, message = "District code must be <= 40 characters")
    private String districtCode;

    @Size(max = 120, message = "City must be <= 120 characters")
    private String city;

    @Size(max = 40, message = "Province code must be <= 40 characters")
    private String provinceCode;

    @Digits(integer = 3, fraction = 7, message = "Latitude format invalid")
    @DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
    @DecimalMax(value = "90.0", message = "Latitude must be <= 90")
    private BigDecimal latitude;

    @Digits(integer = 3, fraction = 7, message = "Longitude format invalid")
    @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
    @DecimalMax(value = "180.0", message = "Longitude must be <= 180")
    private BigDecimal longitude;

    // =========================
    // PRICE (base price)
    // =========================
    @NotNull(message = "Hourly rate is required")
    @Digits(integer = 10, fraction = 2, message = "Hourly rate format invalid")
    @PositiveOrZero(message = "Hourly rate must be >= 0")
    private BigDecimal hourlyRate = BigDecimal.ZERO;

    @NotNull(message = "Open time is required")
    private LocalTime openTime;

    @NotNull(message = "Close time is required")
    private LocalTime closeTime;

    @AssertTrue(message = "Open time must be before close time")
    public boolean isOpenCloseValid() {
        if (openTime == null || closeTime == null) return true; 
        return openTime.isBefore(closeTime);
    }

    // =========================
    // Others
    // =========================
    private Map<String, Object> amenities = new HashMap<>();

    @NotNull(message = "isPublic flag is required")
    private Boolean isPublic = true;

    @NotNull(message = "Status is required")
    private CourtStatus status = CourtStatus.ACTIVE;

    @Size(max = 50, message = "Photos max 50 items")
    private List<
            @NotBlank(message = "Photo url must not be blank")
            @Size(max = 2000, message = "Photo url is too long")
            String
            > photos = new ArrayList<>();
}

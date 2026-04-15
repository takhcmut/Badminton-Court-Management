package com.badmintonclub.modules.court.domain.model;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.UUID;

public interface OwnerCourtDetailDto {
    UUID getId();
    String getName();
    String getCoverPhotoUrl();
    String getAddressLine();
    String getWard();
    String getDistrict();
    String getCity();

    BigDecimal getLatitude();
    BigDecimal getLongitude();

    BigDecimal getHourlyRate();
    BigDecimal getMinPricePerHour();
    BigDecimal getMaxPricePerHour();
    Boolean getHasPricingRules();

    Boolean getIsPublic();
    String getStatus();

    Object getAmenities();
    Integer getAmenitiesCount();

    Double getAvgRating();
    Long getReviewCount();
    Long getActiveBookingCount();
    BigDecimal getTotalRevenue();
    Long getReportCount();

    LocalTime getOpenTime();
    LocalTime getCloseTime();

    String getSchedulesJson();      
    String getPricingRulesJson();   
}

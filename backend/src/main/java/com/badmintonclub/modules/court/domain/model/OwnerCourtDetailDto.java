package com.badmintonclub.modules.court.domain.model;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.UUID;

public interface OwnerCourtDetailDto {
    UUID getId();
    String getName();
    String getAddressLine();
    String getWard();
    String getDistrict();
    String getCity();
    BigDecimal getHourlyRate();
    Boolean getIsPublic();
    String getStatus();
    String getAmenities();
    Integer getAmenitiesCount();
    Double getAvgRating();
    Long getReviewCount();
    LocalTime getOpenTime();
    LocalTime getCloseTime();
}
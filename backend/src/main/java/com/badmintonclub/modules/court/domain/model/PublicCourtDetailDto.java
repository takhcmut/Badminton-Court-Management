package com.badmintonclub.modules.court.domain.model;
import java.math.BigDecimal;
import java.util.UUID;

public interface PublicCourtDetailDto {
    UUID getId();
    String getName();
    String getAddressLine();
    String getWard();
    String getDistrict();
    String getCity();
    BigDecimal getHourlyRate();
    String getStatus();
    String getAmenities();
    Integer getAmenitiesCount();
    Double getAvgRating();
    Long getReviewCount();
}

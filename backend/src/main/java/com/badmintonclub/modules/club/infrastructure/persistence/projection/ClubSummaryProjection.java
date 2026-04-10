package com.badmintonclub.modules.club.infrastructure.persistence.projection;

import java.util.UUID;

public interface ClubSummaryProjection {
    UUID getId();
    String getName();
    String getDescription();
    String getCity();
    String getDistrict();
    String getSkillLevel();
    String getScheduleText();
    String getContactInfo();
    String getImageUrl();
    Long getMemberCount();
}

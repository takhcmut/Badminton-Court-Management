package com.badmintonclub.common.response.club;

import java.util.UUID;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class ClubSummaryResponse {
    private UUID id;
    private String name;
    private String description;
    private String city;
    private String district;
    private String skillLevel;
    private String scheduleText;
    private String contactInfo;
    private String imageUrl;
    private long memberCount;
    private boolean canManage;
    private boolean canEdit;
}

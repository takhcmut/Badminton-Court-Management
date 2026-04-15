package com.badmintonclub.common.response.club;

import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class ClubDetailResponse {
    private UUID id;
    private String name;
    private String description;
    private String city;
    private String district;
    private String locationText;
    private String skillLevel;
    private String joinApprovalMode;
    private String scheduleText;
    private String contactInfo;
    private String clubRules;
    private String imageUrl;
    private long memberCount;
    private ClubViewerPermissionsResponse permissions;
    private List<ClubMemberResponse> members;
}

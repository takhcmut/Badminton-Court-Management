package com.badmintonclub.common.response.club;

import java.util.List;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class MyClubsResponse {
    private List<ClubSummaryResponse> managedClubs;
    private List<ClubSummaryResponse> joinedClubs;
    private List<ClubInvitationResponse> pendingInvitations;
}

package com.badmintonclub.common.response.club;

import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class ClubManagementResponse {
    private ClubDetailResponse club;
    private long pendingJoinRequestCount;
    private List<ClubJoinRequestResponse> joinRequests;
    private List<UUID> pendingInvitationUserIds;
}

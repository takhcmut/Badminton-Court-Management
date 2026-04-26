package com.badmintonclub.common.response.club;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class ClubViewerPermissionsResponse {
    private boolean canManage;
    private boolean canEdit;
    private boolean canDelete;
    private boolean canInviteMember;
    private boolean canReviewJoinRequests;
    private boolean canRemoveMembers;
    private boolean canChangeMemberRoles;
    private boolean canJoin;
    private boolean member;
    private boolean leader;
    private boolean pendingJoinRequest;
    private boolean pendingInvitation;
    private boolean declinedInvitation;
}

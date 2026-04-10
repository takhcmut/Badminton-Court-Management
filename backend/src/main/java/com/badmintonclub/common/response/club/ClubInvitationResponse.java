package com.badmintonclub.common.response.club;

import java.util.UUID;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class ClubInvitationResponse {
    private UUID id;
    private UUID clubId;
    private String clubName;
    private String city;
    private String district;
    private String clubImageUrl;
    private String invitedByName;
    private String invitedByEmail;
    private String invitedAtLabel;
    private String status;
}

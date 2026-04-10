package com.badmintonclub.common.response.club;

import java.util.UUID;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class ClubJoinRequestResponse {
    private UUID id;
    private UUID userId;
    private String fullName;
    private String email;
    private String message;
    private String requestedAtLabel;
}

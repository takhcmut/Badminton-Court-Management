package com.badmintonclub.common.request.club;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClubInviteMemberRequest {

    @NotNull(message = "User id is required")
    private UUID userId;
}

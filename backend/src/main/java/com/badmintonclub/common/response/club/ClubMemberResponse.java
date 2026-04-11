package com.badmintonclub.common.response.club;

import java.util.UUID;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class ClubMemberResponse {
    private UUID userId;
    private String fullName;
    private String email;
    private String role;
    private String roleLabel;
    private String initials;
    private String joinedAtLabel;
    private boolean removable;
}

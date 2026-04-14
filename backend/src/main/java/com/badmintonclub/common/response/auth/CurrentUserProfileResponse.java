package com.badmintonclub.common.response.auth;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CurrentUserProfileResponse {
    private UUID id;
    private String email;
    private String fullName;
    private String phone;
    private String skillLevel;
    private Long currentBalance;
    private OffsetDateTime createdAt;
    private Set<String> roles;
}

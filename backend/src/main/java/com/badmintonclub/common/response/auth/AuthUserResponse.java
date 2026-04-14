package com.badmintonclub.common.response.auth;

import java.util.Set;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuthUserResponse {
    private UUID id;
    private String email;
    private String fullName;
    private String skillLevel;
    private Set<String> roles;
}

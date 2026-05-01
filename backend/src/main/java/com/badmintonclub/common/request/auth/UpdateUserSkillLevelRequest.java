package com.badmintonclub.common.request.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserSkillLevelRequest(
        @NotBlank @Size(max = 60) String skillLevel
) {
}

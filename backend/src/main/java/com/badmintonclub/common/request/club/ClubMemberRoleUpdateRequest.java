package com.badmintonclub.common.request.club;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ClubMemberRoleUpdateRequest {
    @NotBlank
    private String role;
}

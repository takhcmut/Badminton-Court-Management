package com.badmintonclub.modules.staff.domain.dto;

import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AssignableStaffUserDto {
    private UUID userId;
    private String fullName;
    private String email;
    private String phone;
    private String status;
}

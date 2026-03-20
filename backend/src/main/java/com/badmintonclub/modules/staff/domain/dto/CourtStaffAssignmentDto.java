package com.badmintonclub.modules.staff.domain.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CourtStaffAssignmentDto {
    private UUID assignmentId;
    private UUID userId;
    private String fullName;
    private String email;
    private Boolean isActive;
    private String note;
    private OffsetDateTime assignedAt;
}

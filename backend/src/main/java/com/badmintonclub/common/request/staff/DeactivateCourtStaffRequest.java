package com.badmintonclub.common.request.staff;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeactivateCourtStaffRequest {
    private String note;
    @NotNull(message = "actorId must not be null")
    private UUID actorId;
}
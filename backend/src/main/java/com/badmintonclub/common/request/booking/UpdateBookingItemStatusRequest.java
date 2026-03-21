package com.badmintonclub.common.request.booking;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateBookingItemStatusRequest {

    @NotBlank(message = "action is required")
    private String action;

    private String reason;

    @NotNull(message = "actorUserId is required")
    private UUID actorUserId;
}
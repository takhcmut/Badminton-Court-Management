package com.badmintonclub.common.request.booking;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateBookingItemStatusRequest {

    @NotBlank(message = "action is required")
    private String action;

    private String reason;
}
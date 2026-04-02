package com.badmintonclub.common.request.booking;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScanQrRequest {
    @NotBlank
    private String token;

    @NotNull
    private UUID bookingItemId;
}

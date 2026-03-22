package com.badmintonclub.common.request.booking;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateBookingRequest {

    @NotNull(message = "Court must not be empty")
    private UUID courtId;

    private UUID bookedByUserId;

    @NotNull(message = "Guest status must not be empty")
    private Boolean isGuest;

    @Size(max = 150, message = "Guest name must not exceed 150 characters")
    private String guestName;

    @Size(max = 20, message = "Guest phone number must not exceed 20 characters")
    private String guestPhone;

    @Size(max = 1000, message = "Note must not exceed 1000 characters")
    private String note;

    @Valid
    @NotEmpty(message = "Booking slot list must not be empty")
    private List<CreateBookingItemRequest> items = new ArrayList<>();

    @AssertTrue(message = "Invalid booker information")
    public boolean isBookerInfoValid() {
        if (Boolean.TRUE.equals(isGuest)) {
            return guestName != null && !guestName.isBlank()
                    && guestPhone != null && !guestPhone.isBlank();
        }
        return bookedByUserId != null;
    }
}
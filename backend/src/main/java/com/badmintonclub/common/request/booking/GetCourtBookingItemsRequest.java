package com.badmintonclub.common.request.booking;

import java.time.OffsetDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import com.badmintonclub.modules.booking.domain.model.BookingStatus;

import jakarta.validation.constraints.AssertTrue;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GetCourtBookingItemsRequest {

    private BookingStatus status;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private OffsetDateTime from;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private OffsetDateTime to;

    @AssertTrue(message = "from must be before or equal to to")
    public boolean isValidRange() {
        if (from == null || to == null) {
            return true;
        }
        return !from.isAfter(to);
    }
}
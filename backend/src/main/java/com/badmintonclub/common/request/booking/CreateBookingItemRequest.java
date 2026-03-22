package com.badmintonclub.common.request.booking;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.badmintonclub.modules.booking.domain.model.TimeRange;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateBookingItemRequest implements TimeRange {

    @NotNull(message = "Start time must not be empty")
    private OffsetDateTime startTime;

    @NotNull(message = "End time must not be empty")
    private OffsetDateTime endTime;

    @Size(max = 1000, message = "Slot note must not exceed 1000 characters")
    private String note;

    @NotNull(message = "Price must not be empty")
    @DecimalMin(value = "0", inclusive = true, message = "Price must not be less than 0")
    private BigDecimal price;

    @AssertTrue(message = "Start time must be before end time")
    public boolean isTimeRangeValid() {
        if (startTime == null || endTime == null) {
            return true;
        }
        return startTime.isBefore(endTime);
    }
}
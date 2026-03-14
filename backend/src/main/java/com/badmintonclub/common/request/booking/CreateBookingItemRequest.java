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
public class CreateBookingItemRequest implements TimeRange{

    @NotNull(message = "Thời gian bắt đầu không được để trống")
    private OffsetDateTime startTime;

    @NotNull(message = "Thời gian kết thúc không được để trống")
    private OffsetDateTime endTime;

    @Size(max = 1000, message = "Ghi chú khung giờ không được vượt quá 1000 ký tự")
    private String note;

    @NotNull(message = "Giá không được nhỏ hơn không")
    @DecimalMin(value = "0", inclusive = true, message = "Giá không được nhỏ hơn 0")
    private BigDecimal price;

    @AssertTrue(message = "Thời gian bắt đầu phải nhỏ hơn thời gian kết thúc")
    public boolean isTimeRangeValid() {
        if (startTime == null || endTime == null) {
            return true;
        }
        return startTime.isBefore(endTime);
    }
}
package com.badmintonclub.common.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CourtAvailabilityRequest {

    @NotBlank(message = "date không được để trống")
    @Pattern(
        regexp = "^\\d{4}-\\d{2}-\\d{2}$",
        message = "date phải đúng định dạng yyyy-MM-dd"
    )
    private String date;
}
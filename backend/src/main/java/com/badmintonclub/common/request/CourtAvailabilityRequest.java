package com.badmintonclub.common.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CourtAvailabilityRequest {

    @NotBlank(message = "date cannot be blank")
    @Pattern(
        regexp = "^\\d{4}-\\d{2}-\\d{2}$",
        message = "date must be in yyyy-MM-dd format"
    )
    private String date;
}
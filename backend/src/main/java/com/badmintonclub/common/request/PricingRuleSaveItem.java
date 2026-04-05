package com.badmintonclub.common.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Pattern;

@Data
public class PricingRuleSaveItem {

    private UUID id;

    @Size(max = 100, message = "name maximum 100 characters")
    private String name;
    
    @NotBlank(message = "startTime cannot be blank")
    @Pattern(
        regexp = "^([01]\\d|2[0-3]):([0-5]\\d)$",
        message = "startTime must be in HH:mm format"
    )
    private String startTime;

    @NotBlank(message = "endTime cannot be blank")
    @Pattern(
        regexp = "^([01]\\d|2[0-3]):([0-5]\\d)$",
        message = "endTime must be in HH:mm format"
    )
    private String endTime;

    @NotNull(message = "multiplier cannot be null")
    @DecimalMin(value = "0.0", inclusive = false, message = "multiplier must be > 0")
    private BigDecimal multiplier;

    @NotEmpty(message = "activeDays cannot be empty")
    private List<
        @NotBlank(message = "activeDays cannot contain empty values")
        @Pattern(
            regexp = "^(MON|TUE|WED|THU|FRI|SAT|SUN)$",
            message = "activeDays only accepts: MON, TUE, WED, THU, FRI, SAT, SUN"
        )
        String
    > activeDays = new ArrayList<>();
}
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

    @Size(max = 100, message = "name tối đa 100 ký tự")
    private String name;
    
    @NotBlank(message = "startTime không được để trống")
    @Pattern(
        regexp = "^([01]\\d|2[0-3]):([0-5]\\d)$",
        message = "startTime phải đúng định dạng HH:mm"
    )
    private String startTime;

    @NotBlank(message = "endTime không được để trống")
    @Pattern(
        regexp = "^([01]\\d|2[0-3]):([0-5]\\d)$",
        message = "endTime phải đúng định dạng HH:mm"
    )
    private String endTime;

    @NotNull(message = "multiplier không được để trống")
    @DecimalMin(value = "0.0", inclusive = false, message = "multiplier phải > 0")
    private BigDecimal multiplier;

    @NotEmpty(message = "activeDays không được để trống")
    private List<
        @NotBlank(message = "activeDays không được chứa giá trị rỗng")
        @Pattern(
            regexp = "^(MON|TUE|WED|THU|FRI|SAT|SUN)$",
            message = "activeDays chỉ nhận: MON, TUE, WED, THU, FRI, SAT, SUN"
        )
        String
    > activeDays = new ArrayList<>();
}
package com.badmintonclub.common.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public class CourtPricingSaveRequest {

    @NotNull(message = "ownerId không được để trống")
    private UUID ownerId;

    @NotNull(message = "basePrice không được để trống")
    @DecimalMin(value = "0.0", inclusive = true, message = "basePrice phải >= 0")
    private BigDecimal basePrice;

    @NotBlank(message = "openingTime không được để trống")
    @Pattern(
        regexp = "^([01]\\d|2[0-3]):([0-5]\\d)$",
        message = "openingTime phải đúng định dạng HH:mm"
    )
    private String openingTime;

    @NotBlank(message = "closingTime không được để trống")
    @Pattern(
        regexp = "^([01]\\d|2[0-3]):([0-5]\\d)$",
        message = "closingTime phải đúng định dạng HH:mm"
    )
    private String closingTime;

    @Valid
    @NotNull(message = "pricingRules không được để null")
    private List<PricingRuleSaveItem> pricingRules = new ArrayList<>();
}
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

    @NotNull(message = "ownerId cannot be null")
    private UUID ownerId;

    @NotNull(message = "basePrice cannot be null")
    @DecimalMin(value = "0.0", inclusive = true, message = "basePrice must be >= 0")
    private BigDecimal basePrice;

    @NotBlank(message = "openingTime cannot be blank")
    @Pattern(
        regexp = "^([01]\\d|2[0-3]):([0-5]\\d)$",
        message = "openingTime must be in HH:mm format"
    )
    private String openingTime;

    @NotBlank(message = "closingTime cannot be blank")
    @Pattern(
        regexp = "^([01]\\d|2[0-3]):([0-5]\\d)$",
        message = "closingTime must be in HH:mm format"
    )
    private String closingTime;

    @Valid
    @NotNull(message = "pricingRules cannot be null")
    private List<PricingRuleSaveItem> pricingRules = new ArrayList<>();
}
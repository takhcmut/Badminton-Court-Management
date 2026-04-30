package com.badmintonclub.common.request.membership;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateMembershipPackageRequest(
        @NotBlank(message = "Package name is required")
        @Size(max = 150, message = "Package name must not exceed 150 characters")
        String name,

        @Size(max = 1000, message = "Description must not exceed 1000 characters")
        String description,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0", inclusive = true, message = "Price must not be less than 0")
        BigDecimal price,

        @NotNull(message = "Duration is required")
        @Min(value = 1, message = "Duration must be at least 1 day")
        Integer durationDays,

        @NotNull(message = "Discount percent is required")
        @Min(value = 0, message = "Discount percent must not be less than 0")
        @Max(value = 100, message = "Discount percent must not exceed 100")
        Integer discountPercent
) {
}

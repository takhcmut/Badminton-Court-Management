package com.badmintonclub.common.request.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record ReviewDetailedRatingsRequest(
        @Min(1) @Max(5) Integer courtQuality,
        @Min(1) @Max(5) Integer lighting,
        @Min(1) @Max(5) Integer cleanliness,
        @Min(1) @Max(5) Integer staffService,
        @Min(1) @Max(5) Integer amenities,
        @Min(1) @Max(5) Integer valueForMoney
) {
}

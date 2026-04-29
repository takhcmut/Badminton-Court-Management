package com.badmintonclub.common.request.review;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ReviewCreateRequest(
        @NotNull @Min(1) @Max(5) Integer rating,
        @Valid ReviewDetailedRatingsRequest detailedRatings,
        @Size(max = 8) List<@Size(max = 80) String> tags,
        @Size(max = 2000) String comment,
        @Size(max = 6) List<@Size(max = 500) String> photoUrls
) {
}

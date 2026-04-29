package com.badmintonclub.common.response.review;

public record ReviewDetailedRatingsResponse(
        Integer courtQuality,
        Integer lighting,
        Integer cleanliness,
        Integer staffService,
        Integer amenities,
        Integer valueForMoney
) {
}

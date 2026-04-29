package com.badmintonclub.common.response.review;

import java.util.List;

public record CourtReviewsResponse(
        List<ReviewResponse> items,
        Long total,
        Integer page,
        Integer limit,
        RatingSummaryResponse summary
) {
}

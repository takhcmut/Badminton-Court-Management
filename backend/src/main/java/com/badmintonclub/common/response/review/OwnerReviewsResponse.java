package com.badmintonclub.common.response.review;

import java.util.List;

public record OwnerReviewsResponse(
        List<ReviewResponse> items,
        RatingSummaryResponse summary,
        List<OwnerReviewCourtOptionResponse> courts
) {
}

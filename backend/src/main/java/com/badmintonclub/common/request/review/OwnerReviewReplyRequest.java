package com.badmintonclub.common.request.review;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OwnerReviewReplyRequest(
        @NotBlank @Size(max = 1600) String message
) {
}

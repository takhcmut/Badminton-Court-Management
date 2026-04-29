package com.badmintonclub.common.request.review;

import jakarta.validation.constraints.Pattern;

public record ReviewVisibilityRequest(
        @Pattern(regexp = "published|hidden", message = "Status must be published or hidden")
        String status
) {
}

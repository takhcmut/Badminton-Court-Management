package com.badmintonclub.modules.review.api;

import com.badmintonclub.common.request.review.OwnerReviewReplyRequest;
import com.badmintonclub.common.request.review.ReviewCreateRequest;
import com.badmintonclub.common.request.review.ReviewPinRequest;
import com.badmintonclub.common.request.review.ReviewReplyRequest;
import com.badmintonclub.common.request.review.ReviewVisibilityRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.review.CourtReviewsResponse;
import com.badmintonclub.common.response.review.OwnerReviewsResponse;
import com.badmintonclub.common.response.review.ReviewReplyResponse;
import com.badmintonclub.common.response.review.ReviewResponse;
import com.badmintonclub.modules.review.application.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping("/api/courts/{courtId}/reviews")
    public ApiResponse<CourtReviewsResponse> listCourtReviews(
            @PathVariable UUID courtId,
            @RequestParam(required = false) Integer rating,
            @RequestParam(defaultValue = "relevant") String sort,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer limit
    ) {
        return ApiResponse.of(
                "COURT_REVIEWS_FETCHED",
                HttpStatus.OK,
                reviewService.listCourtReviews(courtId, rating, sort, page, limit)
        );
    }

    @PostMapping("/api/bookings/{bookingItemId}/reviews")
    public ApiResponse<ReviewResponse> createBookingReview(
            @PathVariable UUID bookingItemId,
            @Valid @RequestBody ReviewCreateRequest request
    ) {
        return ApiResponse.of(
                "BOOKING_REVIEW_CREATED",
                HttpStatus.CREATED,
                reviewService.createBookingReview(bookingItemId, request)
        );
    }

    @PostMapping("/api/booking-items/{bookingItemId}/reviews")
    public ApiResponse<ReviewResponse> createBookingItemReview(
            @PathVariable UUID bookingItemId,
            @Valid @RequestBody ReviewCreateRequest request
    ) {
        return createBookingReview(bookingItemId, request);
    }

    @GetMapping("/api/bookings/{bookingItemId}/reviews/eligibility")
    public ApiResponse<Map<String, Boolean>> bookingReviewEligibility(@PathVariable UUID bookingItemId) {
        return ApiResponse.of(
                "BOOKING_REVIEW_ELIGIBILITY_FETCHED",
                HttpStatus.OK,
                Map.of("hasReviewed", reviewService.hasReviewedBooking(bookingItemId))
        );
    }

    @PostMapping("/api/reviews/{reviewId}/replies")
    public ApiResponse<ReviewReplyResponse> addReply(
            @PathVariable UUID reviewId,
            @Valid @RequestBody ReviewReplyRequest request
    ) {
        return ApiResponse.of("REVIEW_REPLY_CREATED", HttpStatus.CREATED, reviewService.addReply(reviewId, request));
    }

    @PostMapping("/api/reviews/{reviewId}/helpful")
    public ApiResponse<ReviewResponse> markHelpful(@PathVariable UUID reviewId) {
        return ApiResponse.of("REVIEW_HELPFUL_MARKED", HttpStatus.OK, reviewService.markHelpful(reviewId));
    }

    @DeleteMapping("/api/reviews/{reviewId}/helpful")
    public ApiResponse<ReviewResponse> unmarkHelpful(@PathVariable UUID reviewId) {
        return ApiResponse.of("REVIEW_HELPFUL_REMOVED", HttpStatus.OK, reviewService.unmarkHelpful(reviewId));
    }

    @GetMapping("/api/owner/reviews")
    public ApiResponse<OwnerReviewsResponse> listOwnerReviews(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Integer rating,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(required = false) UUID courtId
    ) {
        return ApiResponse.of(
                "OWNER_REVIEWS_FETCHED",
                HttpStatus.OK,
                reviewService.listOwnerReviews(query, rating, status, courtId)
        );
    }

    @PostMapping("/api/owner/reviews/{reviewId}/reply")
    public ApiResponse<ReviewResponse> saveOwnerReply(
            @PathVariable UUID reviewId,
            @Valid @RequestBody OwnerReviewReplyRequest request
    ) {
        return ApiResponse.of("OWNER_REVIEW_REPLY_SAVED", HttpStatus.OK, reviewService.saveOwnerReply(reviewId, request));
    }

    @PatchMapping("/api/owner/reviews/{reviewId}/pin")
    public ApiResponse<ReviewResponse> updatePin(
            @PathVariable UUID reviewId,
            @RequestBody(required = false) ReviewPinRequest request
    ) {
        return ApiResponse.of(
                "OWNER_REVIEW_PIN_UPDATED",
                HttpStatus.OK,
                reviewService.updatePin(reviewId, request == null ? new ReviewPinRequest(null) : request)
        );
    }

    @PatchMapping("/api/owner/reviews/{reviewId}/visibility")
    public ApiResponse<ReviewResponse> updateVisibility(
            @PathVariable UUID reviewId,
            @Valid @RequestBody ReviewVisibilityRequest request
    ) {
        return ApiResponse.of(
                "OWNER_REVIEW_VISIBILITY_UPDATED",
                HttpStatus.OK,
                reviewService.updateVisibility(reviewId, request)
        );
    }
}

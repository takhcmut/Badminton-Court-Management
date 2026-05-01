package com.badmintonclub.modules.review.application;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.review.OwnerReviewReplyRequest;
import com.badmintonclub.common.request.review.ReviewCreateRequest;
import com.badmintonclub.common.request.review.ReviewDetailedRatingsRequest;
import com.badmintonclub.common.request.review.ReviewPinRequest;
import com.badmintonclub.common.request.review.ReviewReplyRequest;
import com.badmintonclub.common.request.review.ReviewVisibilityRequest;
import com.badmintonclub.common.response.review.CourtReviewsResponse;
import com.badmintonclub.common.response.review.OwnerReplyResponse;
import com.badmintonclub.common.response.review.OwnerReviewCourtOptionResponse;
import com.badmintonclub.common.response.review.OwnerReviewsResponse;
import com.badmintonclub.common.response.review.RatingSummaryResponse;
import com.badmintonclub.common.response.review.ReviewDetailedRatingsResponse;
import com.badmintonclub.common.response.review.ReviewReplyResponse;
import com.badmintonclub.common.response.review.ReviewResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtReview;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtReviewRepository;
import com.badmintonclub.modules.loyalty.application.MembershipService;
import com.badmintonclub.modules.review.infrastructure.persistence.entity.ReviewPhotoEntity;
import com.badmintonclub.modules.review.infrastructure.persistence.entity.ReviewReplyEntity;
import com.badmintonclub.modules.review.infrastructure.persistence.jpa.ReviewHelpfulRepository;
import com.badmintonclub.modules.review.infrastructure.persistence.jpa.ReviewPhotoRepository;
import com.badmintonclub.modules.review.infrastructure.persistence.jpa.ReviewReplyRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewService {

    private static final String PUBLISHED = "published";
    private static final String HIDDEN = "hidden";
    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter SESSION_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("MMM d, yyyy, HH:mm").withLocale(Locale.US);

    private final CourtReviewRepository courtReviewRepository;
    private final ReviewReplyRepository reviewReplyRepository;
    private final ReviewPhotoRepository reviewPhotoRepository;
    private final ReviewHelpfulRepository reviewHelpfulRepository;
    private final CourtRepository courtRepository;
    private final BookingItemRepository bookingItemRepository;
    private final BookingParticipantRepository participantRepository;
    private final UserRepository userRepository;
    private final CourtStaffAssignmentRepository staffAssignmentRepository;
    private final CurrentUserFacade currentUserFacade;
    private final MembershipService membershipService;

    @Transactional(readOnly = true)
    public CourtReviewsResponse listCourtReviews(UUID courtId, Integer rating, String sort, Integer page, Integer limit) {
        if (!courtRepository.existsById(courtId)) {
            throw new NotFoundException("COURT_NOT_FOUND", "Court was not found");
        }
        UUID currentUserId = currentUserFacade.getCurrentUserIdOrNull();
        List<CourtReview> allPublished = courtReviewRepository.findByCourtIdAndStatus(courtId, PUBLISHED);
        List<CourtReview> filtered = allPublished.stream()
                .filter(review -> rating == null || Objects.equals(toInteger(review.getRating()), rating))
                .sorted(reviewComparator(sort))
                .toList();

        int safePage = Math.max(1, page == null ? 1 : page);
        int safeLimit = Math.max(1, Math.min(50, limit == null ? 10 : limit));
        int toIndex = Math.min(filtered.size(), safePage * safeLimit);

        List<ReviewResponse> items = filtered.subList(0, toIndex).stream()
                .map(review -> toResponse(review, currentUserId, true, false))
                .toList();

        return new CourtReviewsResponse(
                items,
                (long) filtered.size(),
                safePage,
                safeLimit,
                buildSummary(allPublished)
        );
    }

    @Transactional(readOnly = true)
    public OwnerReviewsResponse listOwnerReviews(String query, Integer rating, String status, UUID courtId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        boolean admin = hasRole("ROLE_ADMIN");
        List<CourtReview> manageable = courtReviewRepository.findManageableReviews(userId, admin);

        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String normalizedStatus = status == null || status.isBlank() ? "all" : status.trim().toLowerCase(Locale.ROOT);

        List<CourtReview> filtered = manageable.stream()
                .filter(review -> courtId == null || review.getCourt().getId().equals(courtId))
                .filter(review -> rating == null || Objects.equals(toInteger(review.getRating()), rating))
                .filter(review -> ownerStatusMatches(review, normalizedStatus))
                .filter(review -> normalizedQuery.isBlank() || searchableText(review).contains(normalizedQuery))
                .sorted(reviewComparator("relevant"))
                .toList();

        List<OwnerReviewCourtOptionResponse> courts = manageable.stream()
                .map(CourtReview::getCourt)
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Court::getId, Court::getName, (left, ignored) -> left, LinkedHashMap::new))
                .entrySet()
                .stream()
                .map(entry -> new OwnerReviewCourtOptionResponse(entry.getKey(), entry.getValue()))
                .toList();

        return new OwnerReviewsResponse(
                filtered.stream().map(review -> toResponse(review, userId, true, true)).toList(),
                buildSummary(manageable),
                courts
        );
    }

    public ReviewResponse createBookingReview(UUID bookingItemId, ReviewCreateRequest request) {
        UUID userId = currentUserFacade.getCurrentUserId();
        validateRating(request.rating());

        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking session was not found"));
        if (item.getCancelledAt() != null
                || item.getBookingOrder().getCancelledAt() != null
                || !(item.getStatus() == BookingStatus.CHECKED_OUT || item.getStatus() == BookingStatus.COMPLETED)) {
            throw new BadRequestException("REVIEW_BOOKING_NOT_COMPLETED", "Reviews are available after checkout is complete");
        }
        if (!participatedInBooking(item, userId)) {
            throw new ForbiddenException("REVIEW_NOT_ELIGIBLE", "Only players with a completed booking can write a review");
        }
        if (courtReviewRepository.existsByBookingItemIdAndUserId(bookingItemId, userId)) {
            throw new ConflictException("REVIEW_ALREADY_EXISTS", "You already reviewed this booking");
        }

        UserEntity user = findCurrentUser(userId);
        CourtReview review = CourtReview.builder()
                .bookingItem(item)
                .court(item.getCourt())
                .user(user)
                .rating(toShort(request.rating()))
                .courtQualityRating(toShort(request.detailedRatings() == null ? null : request.detailedRatings().courtQuality()))
                .lightingRating(toShort(request.detailedRatings() == null ? null : request.detailedRatings().lighting()))
                .cleanlinessRating(toShort(request.detailedRatings() == null ? null : request.detailedRatings().cleanliness()))
                .staffServiceRating(toShort(request.detailedRatings() == null ? null : request.detailedRatings().staffService()))
                .amenitiesRating(toShort(request.detailedRatings() == null ? null : request.detailedRatings().amenities()))
                .valueForMoneyRating(toShort(request.detailedRatings() == null ? null : request.detailedRatings().valueForMoney()))
                .tags(cleanList(request.tags(), 8))
                .comment(blankToNull(request.comment()))
                .status(PUBLISHED)
                .pinned(false)
                .build();
        CourtReview saved = courtReviewRepository.save(review);

        List<String> photoUrls = cleanList(request.photoUrls(), 6);
        for (int index = 0; index < photoUrls.size(); index += 1) {
            reviewPhotoRepository.save(ReviewPhotoEntity.builder()
                    .review(saved)
                    .photoUrl(photoUrls.get(index))
                    .sortOrder(index)
                    .build());
        }

        membershipService.recordXpIfAbsent(userId, "review_submitted", 15, "Submitted review", "review", saved.getId());
        if (!photoUrls.isEmpty()) {
            membershipService.recordXpIfAbsent(userId, "review_photo_added", 5, "Added review photos", "review", saved.getId());
        }

        return toResponse(saved, userId, true, false);
    }

    public ReviewReplyResponse addReply(UUID reviewId, ReviewReplyRequest request) {
        UUID userId = currentUserFacade.getCurrentUserId();
        CourtReview review = getReview(reviewId);
        if (!PUBLISHED.equals(review.getStatus())) {
            throw new BadRequestException("REVIEW_REPLY_UNAVAILABLE", "Hidden reviews cannot receive replies");
        }
        UserEntity user = findCurrentUser(userId);
        ReviewReplyEntity reply = reviewReplyRepository.save(ReviewReplyEntity.builder()
                .review(review)
                .user(user)
                .message(request.message().trim())
                .status(PUBLISHED)
                .build());
        return toReplyResponse(reply);
    }

    public ReviewResponse markHelpful(UUID reviewId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        CourtReview review = getReview(reviewId);
        if (!PUBLISHED.equals(review.getStatus())) {
            throw new BadRequestException("REVIEW_HELPFUL_UNAVAILABLE", "Hidden reviews cannot be marked helpful");
        }
        int inserted = 0;
        try {
            inserted = reviewHelpfulRepository.insertIfAbsent(UUID.randomUUID(), reviewId, userId);
        } catch (DataIntegrityViolationException ignored) {
            // The review/user unique constraint is the final idempotency guard for rapid duplicate clicks.
        }
        if (inserted > 0) {
            if (review.getUser() != null && !review.getUser().getId().equals(userId)) {
                membershipService.recordHelpfulXpCapped(review.getUser().getId(), review.getId(), userId);
            }
        }
        return toResponse(review, userId, true, false);
    }

    public ReviewResponse unmarkHelpful(UUID reviewId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        CourtReview review = getReview(reviewId);
        reviewHelpfulRepository.findByReviewIdAndUserId(reviewId, userId)
                .ifPresent(reviewHelpfulRepository::delete);
        return toResponse(review, userId, true, false);
    }

    public ReviewResponse saveOwnerReply(UUID reviewId, OwnerReviewReplyRequest request) {
        UUID userId = currentUserFacade.getCurrentUserId();
        CourtReview review = getReview(reviewId);
        requireCanManage(review, userId);
        OffsetDateTime now = OffsetDateTime.now();
        review.setOwnerReplyMessage(request.message().trim());
        if (review.getOwnerReplyCreatedAt() == null) {
            review.setOwnerReplyCreatedAt(now);
        }
        review.setOwnerReplyUpdatedAt(now);
        return toResponse(courtReviewRepository.save(review), userId, true, true);
    }

    public ReviewResponse updatePin(UUID reviewId, ReviewPinRequest request) {
        UUID userId = currentUserFacade.getCurrentUserId();
        CourtReview review = getReview(reviewId);
        requireCanManage(review, userId);
        boolean next = request.pinned() == null ? !Boolean.TRUE.equals(review.getPinned()) : request.pinned();
        review.setPinned(next);
        return toResponse(courtReviewRepository.save(review), userId, true, true);
    }

    public ReviewResponse updateVisibility(UUID reviewId, ReviewVisibilityRequest request) {
        UUID userId = currentUserFacade.getCurrentUserId();
        CourtReview review = getReview(reviewId);
        requireCanManage(review, userId);
        String status = request.status() == null || request.status().isBlank()
                ? PUBLISHED
                : request.status().trim().toLowerCase(Locale.ROOT);
        if (!PUBLISHED.equals(status) && !HIDDEN.equals(status)) {
            throw new BadRequestException("REVIEW_STATUS_INVALID", "Status must be published or hidden");
        }
        review.setStatus(status);
        if (HIDDEN.equals(status)) {
            review.setPinned(false);
        }
        return toResponse(courtReviewRepository.save(review), userId, true, true);
    }

    @Transactional(readOnly = true)
    public boolean hasReviewedBooking(UUID bookingItemId) {
        UUID userId = currentUserFacade.getCurrentUserId();
        return courtReviewRepository.existsByBookingItemIdAndUserId(bookingItemId, userId);
    }

    private CourtReview getReview(UUID reviewId) {
        return courtReviewRepository.findReviewDetailById(reviewId)
                .orElseThrow(() -> new NotFoundException("REVIEW_NOT_FOUND", "Review was not found"));
    }

    private boolean participatedInBooking(BookingItemEntity item, UUID userId) {
        boolean bookedByUser = item.getBookingOrder().getBookedByUser() != null
                && userId.equals(item.getBookingOrder().getBookedByUser().getId());
        boolean participant = participantRepository.existsByBookingItemIdAndUserIdAndCancelledAtIsNull(item.getId(), userId);
        return bookedByUser || participant;
    }

    private void requireCanManage(CourtReview review, UUID userId) {
        if (!canManage(review, userId)) {
            throw new ForbiddenException("REVIEW_MANAGEMENT_FORBIDDEN", "You do not have permission to manage this review");
        }
    }

    private boolean canManage(CourtReview review, UUID userId) {
        if (hasRole("ROLE_ADMIN")) {
            return true;
        }
        Court court = review.getCourt();
        if (court == null) {
            return false;
        }
        if (userId.equals(court.getOwnerUserId())) {
            return true;
        }
        return hasRole("ROLE_STAFF")
                && staffAssignmentRepository.existsByCourt_IdAndUser_IdAndIsActiveTrue(court.getId(), userId);
    }

    private ReviewResponse toResponse(CourtReview review, UUID currentUserId, boolean includeReplies, boolean includeHiddenReplies) {
        List<String> photoUrls = reviewPhotoRepository.findByReviewIdOrderBySortOrderAsc(review.getId())
                .stream()
                .map(ReviewPhotoEntity::getPhotoUrl)
                .toList();
        List<ReviewReplyResponse> replies = includeReplies
                ? (includeHiddenReplies
                ? reviewReplyRepository.findByReviewIdOrderByCreatedAtAsc(review.getId())
                : reviewReplyRepository.findByReviewIdAndStatusOrderByCreatedAtAsc(review.getId(), PUBLISHED))
                .stream()
                .map(this::toReplyResponse)
                .toList()
                : List.of();
        long replyCount = includeHiddenReplies
                ? reviewReplyRepository.findByReviewIdOrderByCreatedAtAsc(review.getId()).size()
                : reviewReplyRepository.countByReviewIdAndStatus(review.getId(), PUBLISHED);
        long helpfulCount = reviewHelpfulRepository.countByReviewId(review.getId());
        Boolean helpfulByCurrentUser = currentUserId == null ? false : reviewHelpfulRepository.existsByReviewIdAndUserId(review.getId(), currentUserId);

        return new ReviewResponse(
                review.getId(),
                review.getBookingItem() != null ? review.getBookingItem().getId() : null,
                review.getCourt() != null ? review.getCourt().getId() : null,
                review.getCourt() != null ? review.getCourt().getName() : null,
                sessionMeta(review.getBookingItem()),
                review.getUser() != null ? review.getUser().getId() : null,
                displayName(review.getUser()),
                "",
                toInteger(review.getRating()),
                detailedRatings(review),
                review.getTags() == null ? List.of() : review.getTags(),
                review.getComment(),
                photoUrls,
                helpfulCount,
                helpfulByCurrentUser,
                review.getStatus(),
                Boolean.TRUE.equals(review.getPinned()),
                ownerReply(review),
                replies,
                replyCount,
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }

    private ReviewReplyResponse toReplyResponse(ReviewReplyEntity reply) {
        return new ReviewReplyResponse(
                reply.getId(),
                reply.getReview().getId(),
                reply.getUser().getId(),
                displayName(reply.getUser()),
                "",
                reply.getMessage(),
                0L,
                reply.getStatus(),
                reply.getCreatedAt(),
                reply.getUpdatedAt()
        );
    }

    private RatingSummaryResponse buildSummary(List<CourtReview> reviews) {
        List<CourtReview> visible = reviews.stream()
                .filter(review -> PUBLISHED.equals(review.getStatus()))
                .toList();
        long total = visible.size();
        Map<Integer, Long> distribution = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star -= 1) {
            int rating = star;
            distribution.put(rating, visible.stream()
                    .filter(review -> Objects.equals(toInteger(review.getRating()), rating))
                    .count());
        }
        double average = total == 0
                ? 0d
                : visible.stream().mapToInt(review -> toInteger(review.getRating())).average().orElse(0d);
        double rounded = Math.round(average * 10d) / 10d;
        return new RatingSummaryResponse(rounded, total, distribution);
    }

    private Comparator<CourtReview> reviewComparator(String sort) {
        String normalized = sort == null ? "relevant" : sort.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "newest" -> (left, right) -> compareCreatedDesc(left, right);
            case "highest" -> Comparator
                    .comparing((CourtReview review) -> toInteger(review.getRating()), Comparator.reverseOrder())
                    .thenComparing(this::createdAtOrMin, Comparator.reverseOrder());
            case "lowest" -> Comparator
                    .comparing((CourtReview review) -> toInteger(review.getRating()))
                    .thenComparing(this::createdAtOrMin, Comparator.reverseOrder());
            default -> Comparator
                    .comparing((CourtReview review) -> Boolean.TRUE.equals(review.getPinned()), Comparator.reverseOrder())
                    .thenComparing((CourtReview review) -> reviewHelpfulRepository.countByReviewId(review.getId()), Comparator.reverseOrder())
                    .thenComparing(this::createdAtOrMin, Comparator.reverseOrder());
        };
    }

    private int compareCreatedDesc(CourtReview left, CourtReview right) {
        return createdAtOrMin(right).compareTo(createdAtOrMin(left));
    }

    private OffsetDateTime createdAtOrMin(CourtReview review) {
        return review.getCreatedAt() == null ? OffsetDateTime.MIN : review.getCreatedAt();
    }

    private boolean ownerStatusMatches(CourtReview review, String status) {
        return switch (status) {
            case "published", "hidden" -> status.equals(review.getStatus());
            case "pinned" -> Boolean.TRUE.equals(review.getPinned());
            case "replied" -> review.getOwnerReplyMessage() != null && !review.getOwnerReplyMessage().isBlank();
            case "unreplied" -> review.getOwnerReplyMessage() == null || review.getOwnerReplyMessage().isBlank();
            default -> true;
        };
    }

    private String searchableText(CourtReview review) {
        return String.join(" ",
                displayName(review.getUser()),
                review.getCourt() == null ? "" : review.getCourt().getName(),
                review.getComment() == null ? "" : review.getComment(),
                review.getTags() == null ? "" : String.join(" ", review.getTags())
        ).toLowerCase(Locale.ROOT);
    }

    private ReviewDetailedRatingsResponse detailedRatings(CourtReview review) {
        return new ReviewDetailedRatingsResponse(
                toInteger(review.getCourtQualityRating()),
                toInteger(review.getLightingRating()),
                toInteger(review.getCleanlinessRating()),
                toInteger(review.getStaffServiceRating()),
                toInteger(review.getAmenitiesRating()),
                toInteger(review.getValueForMoneyRating())
        );
    }

    private OwnerReplyResponse ownerReply(CourtReview review) {
        if (review.getOwnerReplyMessage() == null || review.getOwnerReplyMessage().isBlank()) {
            return null;
        }
        return new OwnerReplyResponse(
                ownerReplyAttribution(review),
                review.getOwnerReplyMessage(),
                review.getOwnerReplyCreatedAt(),
                review.getOwnerReplyUpdatedAt()
        );
    }

    private String ownerReplyAttribution(CourtReview review) {
        String courtName = review.getCourt() == null ? null : review.getCourt().getName();
        if (courtName == null || courtName.isBlank()) {
            return "Owner response";
        }
        return courtName.trim() + " Owner";
    }

    private String sessionMeta(BookingItemEntity item) {
        if (item == null) {
            return null;
        }
        return formatSessionTime(item.getStartTime()) + " - " + formatSessionTime(item.getEndTime());
    }

    private String formatSessionTime(OffsetDateTime value) {
        if (value == null) {
            return "";
        }
        return SESSION_DATE_FORMATTER.format(value.atZoneSameInstant(DISPLAY_ZONE));
    }

    private String displayName(UserEntity user) {
        if (user == null) {
            return "Player";
        }
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName();
        }
        return user.getEmail();
    }

    private UserEntity findCurrentUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ForbiddenException("USER_NOT_FOUND", "Current user was not found"));
    }

    private boolean hasRole(String role) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream().anyMatch(a -> role.equals(a.getAuthority()));
    }

    private void validateRating(Integer rating) {
        if (rating == null || rating < 1 || rating > 5) {
            throw new BadRequestException("REVIEW_RATING_REQUIRED", "Overall rating is required");
        }
    }

    private Short toShort(Integer value) {
        return value == null || value <= 0 ? null : value.shortValue();
    }

    private Integer toInteger(Short value) {
        return value == null ? 0 : value.intValue();
    }

    private List<String> cleanList(List<String> input, int limit) {
        if (input == null) {
            return new ArrayList<>();
        }
        return input.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .distinct()
                .limit(limit)
                .toList();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

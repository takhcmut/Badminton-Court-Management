package com.badmintonclub.modules.review.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.badmintonclub.common.response.review.ReviewResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtReview;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtReviewRepository;
import com.badmintonclub.modules.loyalty.application.MembershipService;
import com.badmintonclub.modules.review.infrastructure.persistence.entity.ReviewPhotoEntity;
import com.badmintonclub.modules.review.infrastructure.persistence.jpa.ReviewHelpfulRepository;
import com.badmintonclub.modules.review.infrastructure.persistence.jpa.ReviewPhotoRepository;
import com.badmintonclub.modules.review.infrastructure.persistence.jpa.ReviewReplyRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private CourtReviewRepository courtReviewRepository;

    @Mock
    private ReviewReplyRepository reviewReplyRepository;

    @Mock
    private ReviewPhotoRepository reviewPhotoRepository;

    @Mock
    private ReviewHelpfulRepository reviewHelpfulRepository;

    @Mock
    private CourtRepository courtRepository;

    @Mock
    private BookingItemRepository bookingItemRepository;

    @Mock
    private BookingParticipantRepository participantRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourtStaffAssignmentRepository staffAssignmentRepository;

    @Mock
    private CurrentUserFacade currentUserFacade;

    @Mock
    private MembershipService membershipService;

    @InjectMocks
    private ReviewService reviewService;

    @Test
    @DisplayName("mark helpful treats duplicate helpful rows as idempotent")
    void markHelpful_DuplicateHelpfulRowIsIdempotent() {
        UUID reviewId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();
        Court court = new Court();
        court.setId(UUID.randomUUID());
        court.setName("Court A");
        CourtReview review = CourtReview.builder()
                .id(reviewId)
                .court(court)
                .user(UserEntity.builder().id(authorId).fullName("Reviewer").build())
                .rating((short) 5)
                .status("published")
                .build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);
        when(courtReviewRepository.findReviewDetailById(reviewId)).thenReturn(Optional.of(review));
        when(reviewHelpfulRepository.insertIfAbsent(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(reviewId), org.mockito.ArgumentMatchers.eq(currentUserId)))
                .thenThrow(new DataIntegrityViolationException("duplicate helpful"));
        when(reviewPhotoRepository.findByReviewIdOrderBySortOrderAsc(reviewId)).thenReturn(List.of());
        when(reviewReplyRepository.findByReviewIdAndStatusOrderByCreatedAtAsc(reviewId, "published")).thenReturn(List.of());
        when(reviewReplyRepository.countByReviewIdAndStatus(reviewId, "published")).thenReturn(0L);
        when(reviewHelpfulRepository.countByReviewId(reviewId)).thenReturn(1L);
        when(reviewHelpfulRepository.existsByReviewIdAndUserId(reviewId, currentUserId)).thenReturn(true);

        final ReviewResponse[] response = new ReviewResponse[1];
        assertThatNoException().isThrownBy(() -> response[0] = reviewService.markHelpful(reviewId));

        assertThat(response[0].helpfulCount()).isEqualTo(1L);
        assertThat(response[0].helpfulByCurrentUser()).isTrue();
        verify(membershipService, never()).recordHelpfulXpCapped(authorId, reviewId, currentUserId);
    }

    @Test
    @DisplayName("mark helpful awards review author XP for each different helper without source collision")
    void markHelpful_DifferentUsersRewardSameReview() {
        UUID reviewId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        UUID firstHelperId = UUID.randomUUID();
        UUID secondHelperId = UUID.randomUUID();
        Court court = new Court();
        court.setId(UUID.randomUUID());
        court.setName("Court A");
        CourtReview review = CourtReview.builder()
                .id(reviewId)
                .court(court)
                .user(UserEntity.builder().id(authorId).fullName("Reviewer").build())
                .rating((short) 5)
                .status("published")
                .build();

        when(courtReviewRepository.findReviewDetailById(reviewId)).thenReturn(Optional.of(review));
        when(currentUserFacade.getCurrentUserId()).thenReturn(firstHelperId, secondHelperId);
        when(reviewHelpfulRepository.insertIfAbsent(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq(reviewId),
                org.mockito.ArgumentMatchers.any()
        )).thenReturn(1);
        when(reviewPhotoRepository.findByReviewIdOrderBySortOrderAsc(reviewId)).thenReturn(List.of());
        when(reviewReplyRepository.findByReviewIdAndStatusOrderByCreatedAtAsc(reviewId, "published")).thenReturn(List.of());
        when(reviewReplyRepository.countByReviewIdAndStatus(reviewId, "published")).thenReturn(0L);
        when(reviewHelpfulRepository.countByReviewId(reviewId)).thenReturn(1L, 2L);
        when(reviewHelpfulRepository.existsByReviewIdAndUserId(reviewId, firstHelperId)).thenReturn(true);
        when(reviewHelpfulRepository.existsByReviewIdAndUserId(reviewId, secondHelperId)).thenReturn(true);

        ReviewResponse first = reviewService.markHelpful(reviewId);
        ReviewResponse second = reviewService.markHelpful(reviewId);

        assertThat(first.helpfulByCurrentUser()).isTrue();
        assertThat(second.helpfulByCurrentUser()).isTrue();
        verify(membershipService).recordHelpfulXpCapped(authorId, reviewId, firstHelperId);
        verify(membershipService).recordHelpfulXpCapped(authorId, reviewId, secondHelperId);
    }

    @Test
    @DisplayName("review response includes detailed ratings, photo URLs, and clear owner attribution")
    void markHelpful_ResponseIncludesReviewDetailsMediaAndOwnerAttribution() {
        UUID reviewId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();
        Court court = new Court();
        court.setId(UUID.randomUUID());
        court.setName("Sunrise Court");
        CourtReview review = CourtReview.builder()
                .id(reviewId)
                .court(court)
                .user(UserEntity.builder().id(authorId).fullName("Reviewer").build())
                .rating((short) 5)
                .courtQualityRating((short) 5)
                .cleanlinessRating((short) 4)
                .amenitiesRating((short) 3)
                .lightingRating((short) 5)
                .staffServiceRating((short) 4)
                .valueForMoneyRating((short) 4)
                .ownerReplyMessage("Thanks for playing here.")
                .status("published")
                .build();

        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);
        when(courtReviewRepository.findReviewDetailById(reviewId)).thenReturn(Optional.of(review));
        when(reviewHelpfulRepository.insertIfAbsent(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq(reviewId),
                org.mockito.ArgumentMatchers.eq(currentUserId)
        )).thenReturn(0);
        when(reviewPhotoRepository.findByReviewIdOrderBySortOrderAsc(reviewId)).thenReturn(List.of(
                ReviewPhotoEntity.builder().photoUrl("/uploads/review-photo.jpg").sortOrder(0).build()
        ));
        when(reviewReplyRepository.findByReviewIdAndStatusOrderByCreatedAtAsc(reviewId, "published")).thenReturn(List.of());
        when(reviewReplyRepository.countByReviewIdAndStatus(reviewId, "published")).thenReturn(0L);
        when(reviewHelpfulRepository.countByReviewId(reviewId)).thenReturn(0L);
        when(reviewHelpfulRepository.existsByReviewIdAndUserId(reviewId, currentUserId)).thenReturn(false);

        ReviewResponse response = reviewService.markHelpful(reviewId);

        assertThat(response.detailedRatings().courtQuality()).isEqualTo(5);
        assertThat(response.detailedRatings().cleanliness()).isEqualTo(4);
        assertThat(response.detailedRatings().amenities()).isEqualTo(3);
        assertThat(response.detailedRatings().lighting()).isEqualTo(5);
        assertThat(response.detailedRatings().staffService()).isEqualTo(4);
        assertThat(response.detailedRatings().valueForMoney()).isEqualTo(4);
        assertThat(response.photoUrls()).containsExactly("/uploads/review-photo.jpg");
        assertThat(response.ownerReply().attributionLabel()).isEqualTo("Sunrise Court Owner");
    }
}

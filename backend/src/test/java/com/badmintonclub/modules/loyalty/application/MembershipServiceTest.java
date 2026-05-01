package com.badmintonclub.modules.loyalty.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.loyalty.infrastructure.persistence.entity.XpActivityEntity;
import com.badmintonclub.modules.loyalty.infrastructure.persistence.jpa.XpActivityRepository;
import com.badmintonclub.modules.membership.infrastructure.persistence.jpa.MembershipSubscriptionRepository;

@ExtendWith(MockitoExtension.class)
class MembershipServiceTest {

    @Mock
    private XpActivityRepository xpActivityRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUserFacade currentUserFacade;

    @Mock
    private MembershipSubscriptionRepository membershipSubscriptionRepository;

    @InjectMocks
    private MembershipService membershipService;

    @Test
    @DisplayName("active player level receives configured booking discount")
    void getCourtBookingDiscountPercent_ActivePlayerReceivesDiscount() {
        UUID userId = UUID.randomUUID();
        when(xpActivityRepository.sumXpByUserId(userId)).thenReturn(180);
        when(membershipSubscriptionRepository.findMaxActiveDiscountPercent(any(), any())).thenReturn(0);

        assertThat(membershipService.getCourtBookingDiscountPercent(userId))
                .isEqualTo(MembershipService.ACTIVE_PLAYER_BOOKING_DISCOUNT_PERCENT);
    }

    @Test
    @DisplayName("starter account is not eligible for booking discount")
    void getCourtBookingDiscountPercent_StarterReceivesNoDiscount() {
        UUID userId = UUID.randomUUID();
        when(xpActivityRepository.sumXpByUserId(userId)).thenReturn(0);
        when(membershipSubscriptionRepository.findMaxActiveDiscountPercent(any(), any())).thenReturn(0);

        assertThat(membershipService.getCourtBookingDiscountPercent(userId)).isZero();
    }

    @Test
    @DisplayName("active package discount can make starter account eligible for discount")
    void getCourtBookingDiscountPercent_UsesActivePackageDiscount() {
        UUID userId = UUID.randomUUID();
        when(xpActivityRepository.sumXpByUserId(userId)).thenReturn(0);
        when(membershipSubscriptionRepository.findMaxActiveDiscountPercent(any(), any())).thenReturn(7);

        assertThat(membershipService.getCourtBookingDiscountPercent(userId)).isEqualTo(7);
    }

    @Test
    @DisplayName("duplicate XP source insert is treated as an idempotent no-op")
    void recordXpIfAbsent_DuplicateSourceDoesNotThrow() {
        UUID userId = UUID.randomUUID();
        UUID sourceId = UUID.randomUUID();

        when(xpActivityRepository.existsByUserIdAndTypeAndSourceEntityTypeAndSourceEntityId(
                userId,
                "court_payment",
                "payment_transaction",
                sourceId
        )).thenReturn(false);
        when(userRepository.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).build()));
        when(xpActivityRepository.save(any(XpActivityEntity.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate source"));

        assertThatNoException().isThrownBy(() -> membershipService.recordXpIfAbsent(
                userId,
                "court_payment",
                40,
                "Paid for court booking",
                "payment_transaction",
                sourceId
        ));
    }

    @Test
    @DisplayName("event check-in XP is idempotent by user and event")
    void recordXpIfAbsent_EventCheckinDuplicateSourceDoesNotSave() {
        UUID userId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();

        when(xpActivityRepository.existsByUserIdAndTypeAndSourceEntityTypeAndSourceEntityId(
                userId,
                "event_checkin",
                "event",
                eventId
        )).thenReturn(true);

        membershipService.recordXpIfAbsent(
                userId,
                "event_checkin",
                35,
                "Joined club event and checked in successfully",
                "event",
                eventId
        );

        org.mockito.Mockito.verify(xpActivityRepository, org.mockito.Mockito.never())
                .save(any(XpActivityEntity.class));
    }

    @Test
    @DisplayName("helpful XP uses the helper as source so multiple users can reward the same review")
    void recordHelpfulXpCapped_UsesHelperSpecificSource() {
        UUID authorId = UUID.randomUUID();
        UUID reviewId = UUID.randomUUID();
        UUID helperId = UUID.randomUUID();
        String sourceType = "review:" + reviewId;

        when(xpActivityRepository.sumHelpfulLikeXpForReview(authorId, reviewId, sourceType)).thenReturn(0);
        when(xpActivityRepository.existsByUserIdAndTypeAndSourceEntityTypeAndSourceEntityId(
                authorId,
                "review_helpful_like",
                sourceType,
                helperId
        )).thenReturn(false);
        when(userRepository.findById(authorId)).thenReturn(Optional.of(UserEntity.builder().id(authorId).build()));
        when(xpActivityRepository.save(any(XpActivityEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        membershipService.recordHelpfulXpCapped(authorId, reviewId, helperId);

        ArgumentCaptor<XpActivityEntity> captor = ArgumentCaptor.forClass(XpActivityEntity.class);
        org.mockito.Mockito.verify(xpActivityRepository).save(captor.capture());
        XpActivityEntity saved = captor.getValue();
        assertThat(saved.getUser().getId()).isEqualTo(authorId);
        assertThat(saved.getType()).isEqualTo("review_helpful_like");
        assertThat(saved.getXp()).isEqualTo(2);
        assertThat(saved.getSourceEntityType()).isEqualTo(sourceType);
        assertThat(saved.getSourceEntityId()).isEqualTo(helperId);
    }

    @Test
    @DisplayName("helpful XP cap includes legacy review-scoped XP rows")
    void recordHelpfulXpCapped_RespectsCap() {
        UUID authorId = UUID.randomUUID();
        UUID reviewId = UUID.randomUUID();
        UUID helperId = UUID.randomUUID();
        String sourceType = "review:" + reviewId;

        when(xpActivityRepository.sumHelpfulLikeXpForReview(authorId, reviewId, sourceType)).thenReturn(20);

        membershipService.recordHelpfulXpCapped(authorId, reviewId, helperId);

        org.mockito.Mockito.verify(xpActivityRepository, org.mockito.Mockito.never())
                .save(any(XpActivityEntity.class));
        org.mockito.Mockito.verify(xpActivityRepository, org.mockito.Mockito.never())
                .existsByUserIdAndTypeAndSourceEntityTypeAndSourceEntityId(eq(authorId), eq("review_helpful_like"), eq(sourceType), eq(helperId));
    }
}

package com.badmintonclub.modules.loyalty.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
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
}

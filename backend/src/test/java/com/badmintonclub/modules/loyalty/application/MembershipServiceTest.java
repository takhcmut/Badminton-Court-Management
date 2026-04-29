package com.badmintonclub.modules.loyalty.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.loyalty.infrastructure.persistence.jpa.XpActivityRepository;

@ExtendWith(MockitoExtension.class)
class MembershipServiceTest {

    @Mock
    private XpActivityRepository xpActivityRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUserFacade currentUserFacade;

    @InjectMocks
    private MembershipService membershipService;

    @Test
    @DisplayName("active player level receives configured booking discount")
    void getCourtBookingDiscountPercent_ActivePlayerReceivesDiscount() {
        UUID userId = UUID.randomUUID();
        when(xpActivityRepository.sumXpByUserId(userId)).thenReturn(180);

        assertThat(membershipService.getCourtBookingDiscountPercent(userId))
                .isEqualTo(MembershipService.ACTIVE_PLAYER_BOOKING_DISCOUNT_PERCENT);
    }

    @Test
    @DisplayName("starter account is not eligible for booking discount")
    void getCourtBookingDiscountPercent_StarterReceivesNoDiscount() {
        UUID userId = UUID.randomUUID();
        when(xpActivityRepository.sumXpByUserId(userId)).thenReturn(0);

        assertThat(membershipService.getCourtBookingDiscountPercent(userId)).isZero();
    }
}

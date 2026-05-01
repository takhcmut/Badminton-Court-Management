package com.badmintonclub.modules.payment.application;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.loyalty.application.MembershipService;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;

@ExtendWith(MockitoExtension.class)
class CheckoutRewardServiceTest {

    @Mock
    private MembershipService membershipService;

    @Mock
    private BookingParticipantRepository participantRepository;

    @Mock
    private BookingInviteRepository inviteRepository;

    @InjectMocks
    private CheckoutRewardService checkoutRewardService;

    @Test
    @DisplayName("deposit payment grants court payment XP once through idempotent ledger call")
    void grantCourtPaymentReward_UsesPaymentTransactionAsSource() {
        UUID transactionId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        BookingItemEntity item = BookingItemEntity.builder()
                .bookingOrder(BookingOrderEntity.builder()
                        .bookedByUser(UserEntity.builder().id(userId).build())
                        .build())
                .build();
        PaymentTransactionEntity transaction = PaymentTransactionEntity.builder()
                .id(transactionId)
                .bookingItem(item)
                .build();

        checkoutRewardService.grantCourtPaymentReward(transaction);

        verify(membershipService).recordXpIfAbsent(
                userId,
                "court_payment",
                40,
                "Paid for court booking",
                "payment_transaction",
                transactionId
        );
    }

    @Test
    @DisplayName("invite share payment grants court payment XP to the invited payer")
    void grantCourtPaymentReward_UsesInvitedParticipantAsPayer() {
        UUID transactionId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID invitedUserId = UUID.randomUUID();
        BookingItemEntity item = BookingItemEntity.builder()
                .bookingOrder(BookingOrderEntity.builder()
                        .bookedByUser(UserEntity.builder().id(ownerId).build())
                        .build())
                .build();
        PaymentTransactionEntity transaction = PaymentTransactionEntity.builder()
                .id(transactionId)
                .bookingItem(item)
                .bookingInvite(BookingInviteEntity.builder()
                        .invitedUser(UserEntity.builder().id(invitedUserId).build())
                        .build())
                .build();

        checkoutRewardService.grantCourtPaymentReward(transaction);

        verify(membershipService).recordXpIfAbsent(
                invitedUserId,
                "court_payment",
                40,
                "Paid for court booking",
                "payment_transaction",
                transactionId
        );
    }

    @Test
    @DisplayName("completed checkout grants host, shared participant, and inviter rewards")
    void grantCheckoutCompletedRewards_GrantsExpectedRewards() {
        UUID itemId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        UUID guestId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        UUID inviteId = UUID.randomUUID();
        BookingItemEntity item = BookingItemEntity.builder().id(itemId).build();

        when(participantRepository.findByBookingItemIdAndCancelledAtIsNull(itemId)).thenReturn(List.of(
                BookingParticipantEntity.builder()
                        .id(UUID.randomUUID())
                        .bookingItem(item)
                        .user(UserEntity.builder().id(hostId).build())
                        .isHost(true)
                        .build(),
                BookingParticipantEntity.builder()
                        .id(participantId)
                        .bookingItem(item)
                        .user(UserEntity.builder().id(guestId).build())
                        .isHost(false)
                        .build()
        ));
        when(inviteRepository.findByBookingItemIdAndStatusInAndCancelledAtIsNull(itemId, List.of(BookingInviteStatus.ACCEPTED)))
                .thenReturn(List.of(BookingInviteEntity.builder()
                        .id(inviteId)
                        .invitedByUser(UserEntity.builder().id(hostId).build())
                        .invitedUser(UserEntity.builder().id(guestId).build())
                        .sharePaymentStatus(PaymentStatus.PAID)
                        .build()));

        checkoutRewardService.grantCheckoutCompletedRewards(item);

        verify(membershipService).recordXpIfAbsent(hostId, "host_checkout_completed", 30,
                "Hosted booking checkout completed", "booking_item", itemId);
        verify(membershipService).recordXpIfAbsent(guestId, "shared_session_checkout", 25,
                "Joined shared session and checked out", "booking_participant", participantId);
        verify(membershipService).recordXpIfAbsent(hostId, "friend_invite_checkout", 30,
                "Invited a player who completed checkout", "booking_invite", inviteId);
    }

    @Test
    @DisplayName("completed checkout grants host reward from booking owner when legacy participant row is missing")
    void grantCheckoutCompletedRewards_UsesBookingOwnerAsHostFallback() {
        UUID itemId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        BookingItemEntity item = BookingItemEntity.builder()
                .id(itemId)
                .bookingOrder(BookingOrderEntity.builder()
                        .bookedByUser(UserEntity.builder().id(hostId).build())
                        .build())
                .build();

        when(participantRepository.findByBookingItemIdAndCancelledAtIsNull(itemId)).thenReturn(List.of());
        when(inviteRepository.findByBookingItemIdAndStatusInAndCancelledAtIsNull(itemId, List.of(BookingInviteStatus.ACCEPTED)))
                .thenReturn(List.of());

        checkoutRewardService.grantCheckoutCompletedRewards(item);

        verify(membershipService).recordXpIfAbsent(hostId, "host_checkout_completed", 30,
                "Hosted booking checkout completed", "booking_item", itemId);
    }
}

package com.badmintonclub.modules.payment.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.loyalty.application.MembershipService;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CheckoutRewardService {

    private final MembershipService membershipService;
    private final BookingParticipantRepository participantRepository;
    private final BookingInviteRepository inviteRepository;

    public void grantCourtPaymentReward(PaymentTransactionEntity transaction) {
        if (transaction == null || transaction.getId() == null || transaction.getBookingItem() == null) {
            return;
        }
        UUID payerId = resolvePayerId(transaction);
        if (payerId == null) {
            return;
        }
        membershipService.recordXpIfAbsent(
                payerId,
                "court_payment",
                40,
                "Paid for court booking",
                "payment_transaction",
                transaction.getId()
        );
    }

    private UUID resolvePayerId(PaymentTransactionEntity transaction) {
        if (transaction.getBookingInvite() != null
                && transaction.getBookingInvite().getInvitedUser() != null) {
            return transaction.getBookingInvite().getInvitedUser().getId();
        }

        BookingItemEntity item = transaction.getBookingItem();
        if (item.getBookingOrder() == null || item.getBookingOrder().getBookedByUser() == null) {
            return null;
        }
        return item.getBookingOrder().getBookedByUser().getId();
    }

    public void grantCheckoutCompletedRewards(BookingItemEntity item) {
        if (item == null || item.getId() == null) {
            return;
        }

        List<BookingParticipantEntity> participants =
                participantRepository.findByBookingItemIdAndCancelledAtIsNull(item.getId());
        boolean hostRewardRecorded = false;
        for (BookingParticipantEntity participant : participants) {
            if (participant.getUser() == null) {
                continue;
            }
            if (participant.isHost()) {
                membershipService.recordXpIfAbsent(
                        participant.getUser().getId(),
                        "host_checkout_completed",
                        30,
                        "Hosted booking checkout completed",
                        "booking_item",
                        item.getId()
                );
                hostRewardRecorded = true;
            } else {
                membershipService.recordXpIfAbsent(
                        participant.getUser().getId(),
                        "shared_session_checkout",
                        25,
                        "Joined shared session and checked out",
                        "booking_participant",
                        participant.getId()
                );
            }
        }

        if (!hostRewardRecorded
                && item.getBookingOrder() != null
                && item.getBookingOrder().getBookedByUser() != null) {
            membershipService.recordXpIfAbsent(
                    item.getBookingOrder().getBookedByUser().getId(),
                    "host_checkout_completed",
                    30,
                    "Hosted booking checkout completed",
                    "booking_item",
                    item.getId()
            );
        }

        for (BookingInviteEntity invite : completedPaidInvites(item.getId())) {
            if (invite.getInvitedByUser() == null || invite.getInvitedUser() == null) {
                continue;
            }
            UUID inviterId = invite.getInvitedByUser().getId();
            UUID invitedUserId = invite.getInvitedUser().getId();
            if (inviterId.equals(invitedUserId)) {
                continue;
            }
            membershipService.recordXpIfAbsent(
                    inviterId,
                    "friend_invite_checkout",
                    30,
                    "Invited a player who completed checkout",
                    "booking_invite",
                    invite.getId()
            );
        }
    }

    private List<BookingInviteEntity> completedPaidInvites(UUID bookingItemId) {
        return inviteRepository.findByBookingItemIdAndStatusInAndCancelledAtIsNull(
                        bookingItemId,
                        List.of(BookingInviteStatus.ACCEPTED)
                )
                .stream()
                .filter(invite -> invite.getSharePaymentStatus() == PaymentStatus.PAID)
                .toList();
    }
}

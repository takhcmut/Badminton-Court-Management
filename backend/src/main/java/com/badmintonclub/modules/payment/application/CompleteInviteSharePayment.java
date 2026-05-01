package com.badmintonclub.modules.payment.application;

import java.time.OffsetDateTime;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteAcceptedEvent;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CompleteInviteSharePayment {

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final BookingInviteRepository bookingInviteRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final DomainEventBus domainEventBus;
    private final CheckoutRewardService checkoutRewardService;

    @Transactional
    public void execute(String txnRef) {
        PaymentTransactionEntity txn = paymentTransactionRepository.findByTxnRef(txnRef)
                .orElseThrow(() -> new NotFoundException("PAYMENT_TRANSACTION_NOT_FOUND", "Payment transaction not found"));

        if (txn.getTransactionType() != PaymentTransactionType.INVITE_SHARE) {
            return;
        }

        if (txn.getStatus() == PaymentTransactionStatus.PAID) {
            return;
        }

        BookingInviteEntity invite = txn.getBookingInvite();
        if (invite == null) {
            throw new BadRequestException("BOOKING_INVITE_NOT_FOUND", "Booking invite not found");
        }

        boolean acceptedNow = false;
        if (invite.getStatus() == BookingInviteStatus.PENDING
                && invite.getSource() == com.badmintonclub.modules.booking.domain.model.BookingParticipantSource.HOST_INVITED) {
            // Backward-compatible fallback for legacy invite-share payments.
            invite.setStatus(BookingInviteStatus.ACCEPTED);
            invite.setAcceptedAt(OffsetDateTime.now());
            invite.setDeclinedAt(null);
            acceptedNow = true;
        } else if (invite.getStatus() != BookingInviteStatus.ACCEPTED) {
            return;
        }

        bookingParticipantRepository
                .findFirstByBookingItemIdAndUserIdOrderByCreatedAtDesc(
                        invite.getBookingItem().getId(),
                        invite.getInvitedUser().getId()
                )
                .ifPresentOrElse(existing -> {
                    if (existing.getCancelledAt() == null) {
                        return;
                    }

                    existing.setJoinedByInviteId(invite.getId());
                    existing.setHost(false);
                    existing.setCancelledAt(null);
                    existing.setCancellationReason(null);
                    bookingParticipantRepository.save(existing);
                }, () -> {
                    BookingParticipantEntity participant = BookingParticipantEntity.builder()
                            .bookingItem(invite.getBookingItem())
                            .user(invite.getInvitedUser())
                            .joinedByInviteId(invite.getId())
                            .isHost(false)
                            .cancelledAt(null)
                            .cancellationReason(null)
                            .build();

                    bookingParticipantRepository.save(participant);
                });

        OffsetDateTime now = OffsetDateTime.now();
        invite.setSharePaymentStatus(PaymentStatus.PAID);
        invite.setPaymentDueAt(null);
        bookingInviteRepository.save(invite);

        txn.setStatus(PaymentTransactionStatus.PAID);
        txn.setPaidAt(now);
        txn.setUpdatedAt(now);
        paymentTransactionRepository.save(txn);
        checkoutRewardService.grantCourtPaymentReward(txn);

        if (acceptedNow) {
            domainEventBus.publish(new BookingInviteAcceptedEvent(
                    invite.getId(),
                    invite.getBookingItem().getId(),
                    invite.getInvitedUser().getId(),
                    now
            ));
        }
    }
}

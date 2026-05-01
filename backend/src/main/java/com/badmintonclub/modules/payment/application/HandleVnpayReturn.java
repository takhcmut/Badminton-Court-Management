package com.badmintonclub.modules.payment.application;

import java.time.OffsetDateTime;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteAcceptedEvent;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.membership.domain.MembershipSubscriptionStatus;
import com.badmintonclub.modules.membership.infrastructure.persistence.entity.MembershipSubscriptionEntity;
import com.badmintonclub.modules.membership.infrastructure.persistence.jpa.MembershipSubscriptionRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class HandleVnpayReturn {

    private final VnpayService vnpayService;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final BookingItemRepository bookingItemRepository;
    private final BookingInviteRepository bookingInviteRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final DomainEventBus domainEventBus;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;
    private final CheckoutRewardService checkoutRewardService;
    private final MembershipSubscriptionRepository membershipSubscriptionRepository;

    @Transactional
    public String execute(Map<String, String> params) {
        if (!vnpayService.verifySignature(params)) {
            throw new BadRequestException("INVALID_SIGNATURE", "Invalid VNPAY signature");
        }

        String txnRef = params.get("vnp_TxnRef");
        if (txnRef == null || txnRef.isBlank()) {
            throw new BadRequestException("MISSING_TXN_REF", "Missing VNPAY transaction reference");
        }

        String responseCode = params.get("vnp_ResponseCode");
        String transactionStatus = params.get("vnp_TransactionStatus");

        PaymentTransactionEntity txn = paymentTransactionRepository.findByTxnRef(txnRef)
                .orElseThrow(() -> new NotFoundException(
                        "PAYMENT_TRANSACTION_NOT_FOUND",
                        "Payment transaction not found"
                ));

        if (txn.getStatus() == PaymentTransactionStatus.PAID) {
            return "Transaction already processed";
        }

        if (txn.getStatus() == PaymentTransactionStatus.FAILED) {
            return "Transaction already failed";
        }

        OffsetDateTime now = OffsetDateTime.now();

        txn.setResponseCode(responseCode);
        txn.setTransactionStatus(transactionStatus);
        txn.setBankCode(params.get("vnp_BankCode"));
        txn.setVnpTransactionNo(params.get("vnp_TransactionNo"));
        txn.setRawResponse(params.toString());
        txn.setUpdatedAt(now);

        boolean success = "00".equals(responseCode) && "00".equals(transactionStatus);

        if (success) {
            txn.setStatus(PaymentTransactionStatus.PAID);
            txn.setPaidAt(now);
            applySuccess(txn, now);
        } else {
            txn.setStatus(PaymentTransactionStatus.FAILED);
            applyFailure(txn, now);
        }

        paymentTransactionRepository.save(txn);
        return success ? "Transaction successful" : "Transaction failed";
    }

    private void applySuccess(PaymentTransactionEntity txn, OffsetDateTime now) {
        PaymentTransactionType type = txn.getTransactionType();
        if (type == null) {
            throw new BadRequestException("MISSING_TRANSACTION_TYPE", "Payment transaction type is missing");
        }

        switch (type) {
            case DEPOSIT -> handleDepositSuccess(txn, now);
            case INVITE_SHARE -> handleInviteShareSuccess(txn, now);
            case FINAL_CHARGE -> handleFinalChargeSuccess(txn);
            case MEMBERSHIP -> handleMembershipSuccess(txn, now);
            case REFUND -> {
                // no-op for now
            }
            default -> throw new BadRequestException(
                    "UNSUPPORTED_TRANSACTION_TYPE",
                    "Unsupported payment transaction type"
            );
        }
    }

    private void applyFailure(PaymentTransactionEntity txn, OffsetDateTime now) {
        PaymentTransactionType type = txn.getTransactionType();
        if (type == null) {
            throw new BadRequestException("MISSING_TRANSACTION_TYPE", "Payment transaction type is missing");
        }

        switch (type) {
            case DEPOSIT -> handleDepositFailure(txn);
            case INVITE_SHARE -> handleInviteShareFailure(txn, now);
            case FINAL_CHARGE -> handleFinalChargeFailure(txn);
            case MEMBERSHIP -> handleMembershipFailure(txn);
            case REFUND -> {
                // no-op for now
            }
            default -> throw new BadRequestException(
                    "UNSUPPORTED_TRANSACTION_TYPE",
                    "Unsupported payment transaction type"
            );
        }
    }

    private void handleDepositSuccess(PaymentTransactionEntity txn, OffsetDateTime now) {
        BookingItemEntity item = requireBookingItem(txn);

        // Successful deposit does not change booking status.
        // If court owner has confirmed, remains CONFIRMED.
        if (item.getStatus() == BookingStatus.PENDING) {
            // block incorrect status if old flow remains
            item.setStatus(BookingStatus.CONFIRMED);
            if (item.getApprovedAt() == null) {
                item.setApprovedAt(now);
            }
        }

        recalculateBookingItemPaymentStatus(item);
        checkoutRewardService.grantCourtPaymentReward(txn);
    }

    private void handleDepositFailure(PaymentTransactionEntity txn) {
        BookingItemEntity item = requireBookingItem(txn);

        // Deposit failed => booking does not meet payment requirements.
        item.setPaymentStatus(PaymentStatus.FAILED);
        bookingItemRepository.save(item);
    }

    private void handleInviteShareSuccess(PaymentTransactionEntity txn, OffsetDateTime now) {
        BookingInviteEntity invite = txn.getBookingInvite();
        if (invite == null) {
            throw new BadRequestException("BOOKING_INVITE_NOT_FOUND", "Booking invite not found");
        }

        if (invite.getCancelledAt() != null || invite.getStatus() == BookingInviteStatus.CANCELLED) {
            return;
        }

        invite.setSharePaymentStatus(PaymentStatus.PAID);
        invite.setPaymentDueAt(null);

        boolean acceptedNow = false;
        if (invite.getStatus() == BookingInviteStatus.PENDING
                && invite.getSource() == com.badmintonclub.modules.booking.domain.model.BookingParticipantSource.HOST_INVITED) {
            // Backward-compatible fallback for legacy invite-share payments created before accept moved ahead of payment.
            invite.setStatus(BookingInviteStatus.ACCEPTED);
            invite.setAcceptedAt(now);
            invite.setDeclinedAt(null);
            acceptedNow = true;
        }

        if (invite.getStatus() == BookingInviteStatus.ACCEPTED) {
            ensureParticipantRow(invite);
        }

        bookingInviteRepository.save(invite);

        if (acceptedNow) {
            domainEventBus.publish(new BookingInviteAcceptedEvent(
                    invite.getId(),
                    invite.getBookingItem().getId(),
                    invite.getInvitedUser().getId(),
                    now
            ));
        }

        recalculateBookingItemPaymentStatus(invite.getBookingItem());
        checkoutRewardService.grantCourtPaymentReward(txn);
    }

    private void handleInviteShareFailure(PaymentTransactionEntity txn, OffsetDateTime now) {
        BookingInviteEntity invite = txn.getBookingInvite();
        if (invite == null) {
            return;
        }

        if (invite.getStatus() == BookingInviteStatus.DECLINED
                || invite.getStatus() == BookingInviteStatus.CANCELLED) {
            return;
        }

        invite.setSharePaymentStatus(PaymentStatus.FAILED);
        if (invite.getStatus() != BookingInviteStatus.ACCEPTED) {
            invite.setAcceptedAt(null);
        }
        bookingInviteRepository.save(invite);

        recalculateBookingItemPaymentStatus(invite.getBookingItem());
    }

    private void ensureParticipantRow(BookingInviteEntity invite) {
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
    }

    private void handleFinalChargeSuccess(PaymentTransactionEntity txn) {
        BookingItemEntity item = requireBookingItem(txn);
        item.setPaymentStatus(PaymentStatus.PAID);
        item.setStatus(BookingStatus.COMPLETED);
        bookingItemRepository.save(item);
        checkoutRewardService.grantCheckoutCompletedRewards(item);
    }

    private void handleFinalChargeFailure(PaymentTransactionEntity txn) {
        BookingItemEntity item = requireBookingItem(txn);
        item.setPaymentStatus(PaymentStatus.FAILED);
        bookingItemRepository.save(item);
    }

    private void handleMembershipSuccess(PaymentTransactionEntity txn, OffsetDateTime now) {
        MembershipSubscriptionEntity subscription = txn.getMembershipSubscription();
        if (subscription == null) {
            throw new BadRequestException("MEMBERSHIP_SUBSCRIPTION_NOT_FOUND", "Membership subscription not found");
        }
        if (subscription.getStatus() == MembershipSubscriptionStatus.ACTIVE) {
            return;
        }
        subscription.setStatus(MembershipSubscriptionStatus.ACTIVE);
        subscription.setStartsAt(now);
        subscription.setExpiresAt(now.plusDays(subscription.getMembershipPackage().getDurationDays()));
        membershipSubscriptionRepository.save(subscription);
    }

    private void handleMembershipFailure(PaymentTransactionEntity txn) {
        MembershipSubscriptionEntity subscription = txn.getMembershipSubscription();
        if (subscription == null || subscription.getStatus() != MembershipSubscriptionStatus.PENDING) {
            return;
        }
        membershipSubscriptionRepository.save(subscription);
    }

    private void recalculateBookingItemPaymentStatus(BookingItemEntity item) {
        if (item == null) {
            throw new BadRequestException("BOOKING_ITEM_NOT_FOUND", "Booking item not found");
        }

        if (paymentCheckinEligibilityService.hasAnyUnpaidRequiredPayment(item.getId())) {
            if (paymentCheckinEligibilityService.hasPaidDeposit(item.getId())) {
                item.setPaymentStatus(PaymentStatus.PENDING);
            } else {
                item.setPaymentStatus(PaymentStatus.UNPAID);
            }
        } else {
            item.setPaymentStatus(PaymentStatus.PAID);
        }

        bookingItemRepository.save(item);
    }

    private BookingItemEntity requireBookingItem(PaymentTransactionEntity txn) {
        BookingItemEntity item = txn.getBookingItem();
        if (item == null) {
            throw new BadRequestException("BOOKING_ITEM_NOT_FOUND", "Booking item not found");
        }
        return item;
    }
}

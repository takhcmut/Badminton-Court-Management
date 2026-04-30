package com.badmintonclub.modules.payment.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentProvider;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreateParticipationSharePayment {

    private final BookingInviteRepository bookingInviteRepository;
    private final BookingItemRepository bookingItemRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final VnpayService vnpayService;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;
    private final CheckoutRewardService checkoutRewardService;

    @Transactional
    public Map<String, Object> execute(UUID participationId, UUID currentUserId, String clientIp) {
        BookingInviteEntity invite = bookingInviteRepository.findByIdForUpdate(participationId)
                .orElseThrow(() -> new NotFoundException("BOOKING_PARTICIPATION_NOT_FOUND", "Participation not found"));

        if (invite.getInvitedUser() == null || !invite.getInvitedUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("FORBIDDEN_SHARE_PAYMENT", "Only the participant can pay this share");
        }

        if (invite.getCancelledAt() != null || invite.getStatus() == BookingInviteStatus.CANCELLED) {
            throw new BadRequestException("PARTICIPATION_CANCELLED", "Participation has already been cancelled");
        }

        if (invite.getStatus() != BookingInviteStatus.ACCEPTED) {
            throw new BadRequestException("PARTICIPATION_NOT_CONFIRMED", "Only confirmed participation can pay share");
        }

        if (invite.getSharePaymentStatus() == PaymentStatus.PAID) {
            throw new BadRequestException("SHARE_ALREADY_PAID", "Share has already been paid");
        }

        if (invite.getPaymentDueAt() != null && OffsetDateTime.now().isAfter(invite.getPaymentDueAt())) {
            throw new BadRequestException("SHARE_PAYMENT_EXPIRED", "Share payment deadline has passed");
        }

        PaymentTransactionEntity existingPendingTxn = paymentTransactionRepository
                .findFirstByBookingInviteIdAndTransactionTypeAndStatusOrderByCreatedAtDesc(
                        invite.getId(),
                        PaymentTransactionType.INVITE_SHARE,
                        PaymentTransactionStatus.PENDING
                )
                .orElse(null);

        long shareAmount = resolveShareAmount(invite.getBookingItem());

        OffsetDateTime now = OffsetDateTime.now();

        if (shareAmount == 0L) {
            return completeZeroAmountShare(invite, now);
        }

        if (isRetryBlockedByPendingTransaction(existingPendingTxn, shareAmount)) {
            invite.setSharePaymentStatus(PaymentStatus.PENDING);
            bookingInviteRepository.save(invite);

            return buildResponse(
                    invite,
                    shareAmount,
                    existingPendingTxn.getPaymentUrl(),
                    existingPendingTxn.getTxnRef()
            );
        }

        String txnRef = "SP" + System.currentTimeMillis();
        PaymentTransactionEntity txn = existingPendingTxn != null
                ? existingPendingTxn
                : PaymentTransactionEntity.builder()
                        .id(UUID.randomUUID())
                        .bookingItem(invite.getBookingItem())
                        .bookingInvite(invite)
                        .provider(PaymentProvider.VNPAY)
                        .transactionType(PaymentTransactionType.INVITE_SHARE)
                        .build();

        prepareTransactionForRetry(txn, invite, shareAmount, txnRef, now);

        paymentTransactionRepository.save(txn);

        String paymentUrl = vnpayService.createPaymentUrl(
                txnRef,
                shareAmount,
                txn.getOrderInfo(),
                clientIp
        );

        txn.setPaymentUrl(paymentUrl);
        txn.setUpdatedAt(now);
        paymentTransactionRepository.save(txn);

        invite.setSharePaymentStatus(PaymentStatus.PENDING);
        bookingInviteRepository.save(invite);

        return buildResponse(invite, shareAmount, paymentUrl, txnRef);
    }

    private Map<String, Object> completeZeroAmountShare(BookingInviteEntity invite, OffsetDateTime now) {
        String txnRef = "ZS" + System.currentTimeMillis();
        PaymentTransactionEntity txn = PaymentTransactionEntity.builder()
                .id(UUID.randomUUID())
                .bookingItem(invite.getBookingItem())
                .bookingInvite(invite)
                .provider(PaymentProvider.VNPAY)
                .transactionType(PaymentTransactionType.INVITE_SHARE)
                .txnRef(txnRef)
                .amount(0L)
                .status(PaymentTransactionStatus.PAID)
                .orderInfo("Zero-amount participation share for booking invite " + invite.getId())
                .paidAt(now)
                .createdAt(now)
                .updatedAt(now)
                .build();

        paymentTransactionRepository.save(txn);

        invite.setSharePaymentStatus(PaymentStatus.PAID);
        invite.setPaymentDueAt(null);
        bookingInviteRepository.save(invite);
        ensureParticipantRow(invite);
        recalculateBookingItemPaymentStatus(invite.getBookingItem());
        checkoutRewardService.grantCourtPaymentReward(txn);

        return buildResponse(invite, 0L, null, txnRef);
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
                }, () -> bookingParticipantRepository.save(BookingParticipantEntity.builder()
                        .bookingItem(invite.getBookingItem())
                        .user(invite.getInvitedUser())
                        .joinedByInviteId(invite.getId())
                        .isHost(false)
                        .cancelledAt(null)
                        .cancellationReason(null)
                        .build()));
    }

    private void recalculateBookingItemPaymentStatus(BookingItemEntity item) {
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


    private boolean isRetryBlockedByPendingTransaction(PaymentTransactionEntity txn, long expectedAmount) {
        return txn != null
                && txn.getStatus() == PaymentTransactionStatus.PENDING
                && txn.getAmount() == expectedAmount
                && hasText(txn.getPaymentUrl())
                && vnpayService.isPaymentUrlStillActive(txn.getCreatedAt());
    }

    private void prepareTransactionForRetry(
            PaymentTransactionEntity txn,
            BookingInviteEntity invite,
            long shareAmount,
            String txnRef,
            OffsetDateTime now
    ) {
        txn.setBookingItem(invite.getBookingItem());
        txn.setBookingInvite(invite);
        txn.setProvider(PaymentProvider.VNPAY);
        txn.setTransactionType(PaymentTransactionType.INVITE_SHARE);
        txn.setTxnRef(txnRef);
        txn.setAmount(shareAmount);
        txn.setStatus(PaymentTransactionStatus.PENDING);
        txn.setOrderInfo("Participation share for booking invite " + invite.getId());
        txn.setPaymentUrl(null);
        txn.setPaidAt(null);
        txn.setResponseCode(null);
        txn.setTransactionStatus(null);
        txn.setBankCode(null);
        txn.setVnpTransactionNo(null);
        txn.setRawResponse(null);
        txn.setCreatedAt(now);
        txn.setUpdatedAt(now);
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private long resolveShareAmount(BookingItemEntity item) {
        BigDecimal shareAmount = item.getShareAmount();
        if (shareAmount == null || shareAmount.signum() <= 0) {
            int targetPlayerCount = item.getTargetPlayerCount() == null ? 0 : item.getTargetPlayerCount();
            if (targetPlayerCount <= 0 || item.getPrice() == null) {
                throw new BadRequestException("INVALID_SHARE_AMOUNT", "Share amount is invalid");
            }

            shareAmount = item.getPrice().divide(BigDecimal.valueOf(targetPlayerCount), 0, RoundingMode.HALF_UP);
        }

        return shareAmount.longValueExact();
    }

    private Map<String, Object> buildResponse(
            BookingInviteEntity invite,
            long amount,
            String paymentUrl,
            String txnRef
    ) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("participationId", invite.getId());
        result.put("bookingItemId", invite.getBookingItem() != null ? invite.getBookingItem().getId() : null);
        result.put("amount", BigDecimal.valueOf(amount));
        result.put("paymentUrl", paymentUrl);
        result.put("txnRef", txnRef);
        result.put("expiredAt", invite.getPaymentDueAt());
        return result;
    }
}

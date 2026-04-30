package com.badmintonclub.modules.payment.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.payment.CreateDepositPaymentRequest;
import com.badmintonclub.common.response.payment.CreateDepositPaymentResponse;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemRepresentativeEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepresentativeRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentProvider;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreateDepositPaymentService {

    private static final BigDecimal DEPOSIT_RATE = new BigDecimal("0.5");
    private static final long DEPOSIT_TIMEOUT_HOURS = 12L;

    private final BookingItemRepository bookingItemRepository;
    private final BookingItemRepresentativeRepository bookingItemRepresentativeRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final VnpayService vnpayService;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;
    private final CheckoutRewardService checkoutRewardService;

    @Transactional
    public CreateDepositPaymentResponse execute(CreateDepositPaymentRequest request, String clientIp) {
        BookingItemEntity item = bookingItemRepository.findByIdForUpdate(request.getBookingItemId())
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item not found"));

        BookingItemRepresentativeEntity representative = bookingItemRepresentativeRepository
                .findByBookingItemId(item.getId())
                .orElseThrow(() -> new BadRequestException(
                        "BOOKING_ITEM_REPRESENTATIVE_NOT_FOUND",
                        "Booking item has no representative"
                ));

        validate(item, representative, request.getUserId());

        OffsetDateTime expiredAt = resolveDepositExpiredAt(item);

        if (expiredAt != null && OffsetDateTime.now().isAfter(expiredAt)) {
            throw new BadRequestException("DEPOSIT_PAYMENT_EXPIRED", "Deposit payment deadline has passed");
        }

        PaymentTransactionEntity existingPendingTxn = paymentTransactionRepository
                .findFirstByBookingItemIdAndTransactionTypeAndStatusOrderByCreatedAtDesc(
                        item.getId(),
                        PaymentTransactionType.DEPOSIT,
                        PaymentTransactionStatus.PENDING
                )
                .orElse(null);

        BigDecimal depositAmountDecimal = safe(item.getPrice())
                .multiply(DEPOSIT_RATE)
                .setScale(0, RoundingMode.HALF_UP);

        long depositAmount = depositAmountDecimal.longValue();

        OffsetDateTime now = OffsetDateTime.now();

        if (depositAmount == 0L) {
            return completeZeroAmountDeposit(item, depositAmountDecimal, expiredAt, now);
        }

        if (isRetryBlockedByPendingTransaction(existingPendingTxn, depositAmount)) {
            return CreateDepositPaymentResponse.builder()
                    .bookingItemId(item.getId())
                    .depositAmount(depositAmountDecimal)
                    .paymentUrl(existingPendingTxn.getPaymentUrl())
                    .txnRef(existingPendingTxn.getTxnRef())
                    .expiredAt(expiredAt)
                    .build();
        }

        String txnRef = "DP" + System.currentTimeMillis();

        PaymentTransactionEntity txn = existingPendingTxn != null
                ? existingPendingTxn
                : PaymentTransactionEntity.builder()
                        .id(UUID.randomUUID())
                        .bookingItem(item)
                        .bookingInvite(null)
                        .provider(PaymentProvider.VNPAY)
                        .transactionType(PaymentTransactionType.DEPOSIT)
                        .build();

        prepareTransactionForRetry(txn, item, depositAmount, txnRef, now);

        paymentTransactionRepository.save(txn);

        String paymentUrl = vnpayService.createPaymentUrl(
                txnRef,
                depositAmount,
                txn.getOrderInfo(),
                clientIp
        );

        txn.setPaymentUrl(paymentUrl);
        txn.setUpdatedAt(now);
        paymentTransactionRepository.save(txn);

        return CreateDepositPaymentResponse.builder()
                .bookingItemId(item.getId())
                .depositAmount(depositAmountDecimal)
                .paymentUrl(paymentUrl)
                .txnRef(txnRef)
                .expiredAt(expiredAt)
                .build();
    }

    private CreateDepositPaymentResponse completeZeroAmountDeposit(
            BookingItemEntity item,
            BigDecimal depositAmountDecimal,
            OffsetDateTime expiredAt,
            OffsetDateTime now
    ) {
        String txnRef = "ZD" + System.currentTimeMillis();
        PaymentTransactionEntity txn = PaymentTransactionEntity.builder()
                .id(UUID.randomUUID())
                .bookingItem(item)
                .bookingInvite(null)
                .provider(PaymentProvider.VNPAY)
                .transactionType(PaymentTransactionType.DEPOSIT)
                .txnRef(txnRef)
                .amount(0L)
                .status(PaymentTransactionStatus.PAID)
                .orderInfo("Zero-amount deposit covered for booking item " + item.getId())
                .paidAt(now)
                .createdAt(now)
                .updatedAt(now)
                .build();

        paymentTransactionRepository.save(txn);

        if (item.getStatus() == BookingStatus.PENDING) {
            item.setStatus(BookingStatus.CONFIRMED);
            if (item.getApprovedAt() == null) {
                item.setApprovedAt(now);
            }
        }
        if (paymentCheckinEligibilityService.hasAnyUnpaidRequiredPayment(item.getId())) {
            item.setPaymentStatus(PaymentStatus.PENDING);
        } else {
            item.setPaymentStatus(PaymentStatus.PAID);
        }
        bookingItemRepository.save(item);
        checkoutRewardService.grantCourtPaymentReward(txn);

        return CreateDepositPaymentResponse.builder()
                .bookingItemId(item.getId())
                .depositAmount(depositAmountDecimal)
                .paymentUrl(null)
                .txnRef(txnRef)
                .expiredAt(expiredAt)
                .build();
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
            BookingItemEntity item,
            long depositAmount,
            String txnRef,
            OffsetDateTime now
    ) {
        txn.setBookingItem(item);
        txn.setBookingInvite(null);
        txn.setProvider(PaymentProvider.VNPAY);
        txn.setTransactionType(PaymentTransactionType.DEPOSIT);
        txn.setTxnRef(txnRef);
        txn.setAmount(depositAmount);
        txn.setStatus(PaymentTransactionStatus.PENDING);
        txn.setOrderInfo("50 percent deposit for booking item " + item.getId());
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

    private void validate(
            BookingItemEntity item,
            BookingItemRepresentativeEntity representative,
            UUID actorUserId
    ) {
        if (item.getCancelledAt() != null) {
            throw new BadRequestException("BOOKING_CANCELLED", "Booking item has been cancelled");
        }

        if (!representative.getRepresentativeUser().getId().equals(actorUserId)) {
            throw new BadRequestException(
                    "FORBIDDEN_DEPOSIT_PAYMENT",
                    "Only representative can pay deposit"
            );
        }

        boolean alreadyPaid = paymentTransactionRepository
                .existsByBookingItemIdAndTransactionTypeAndStatus(
                        item.getId(),
                        PaymentTransactionType.DEPOSIT,
                        PaymentTransactionStatus.PAID
                );

        if (alreadyPaid) {
            throw new BadRequestException("DEPOSIT_ALREADY_PAID", "Deposit has already been paid");
        }

        if (item.getStatus() != BookingStatus.CONFIRMED
                && item.getStatus() != BookingStatus.PENDING) {
            throw new BadRequestException(
                    "INVALID_BOOKING_ITEM_STATUS",
                    "Booking item is not eligible for deposit payment"
            );
        }
    }

    private OffsetDateTime resolveDepositExpiredAt(BookingItemEntity item) {
        if (item.getApprovedAt() == null) {
            return null;
        }
        return item.getApprovedAt().plusHours(DEPOSIT_TIMEOUT_HOURS);
    }

    private BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}

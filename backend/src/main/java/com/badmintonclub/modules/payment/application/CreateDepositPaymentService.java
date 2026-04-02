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
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepresentativeRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentProvider;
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

    @Transactional
    public CreateDepositPaymentResponse execute(CreateDepositPaymentRequest request, String clientIp) {
        BookingItemEntity item = bookingItemRepository.findById(request.getBookingItemId())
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

        if (existingPendingTxn != null) {
            existingPendingTxn.setStatus(PaymentTransactionStatus.FAILED);
            existingPendingTxn.setUpdatedAt(OffsetDateTime.now());
            paymentTransactionRepository.save(existingPendingTxn);
        }

        String txnRef = "DP" + System.currentTimeMillis();

        PaymentTransactionEntity txn = PaymentTransactionEntity.builder()
                .id(UUID.randomUUID())
                .bookingItem(item)
                .bookingInvite(null)
                .provider(PaymentProvider.VNPAY)
                .transactionType(PaymentTransactionType.DEPOSIT)
                .txnRef(txnRef)
                .amount(depositAmount)
                .status(PaymentTransactionStatus.PENDING)
                .orderInfo("50 percent deposit for booking item " + item.getId())
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();

        paymentTransactionRepository.save(txn);

        String paymentUrl = vnpayService.createPaymentUrl(
                txnRef,
                depositAmount,
                txn.getOrderInfo(),
                clientIp
        );

        txn.setPaymentUrl(paymentUrl);
        paymentTransactionRepository.save(txn);

        return CreateDepositPaymentResponse.builder()
                .bookingItemId(item.getId())
                .depositAmount(depositAmountDecimal)
                .paymentUrl(paymentUrl)
                .txnRef(txnRef)
                .expiredAt(expiredAt)
                .build();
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

        if (item.getStatus() != BookingStatus.CONFIRMED) {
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

package com.badmintonclub.modules.payment.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.response.booking.CheckoutSettlementResponse;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentProvider;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SettleCheckoutPayment {

    private final BookingItemRepository bookingItemRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final VnpayService vnpayService;

    @Transactional
    public CheckoutSettlementResponse execute(UUID bookingItemId, long finalAmount, String clientIp) {
        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item not found"));

        validate(item, finalAmount);

        long prepaidAmount = resolveCollectedAmount(item.getId());
        long amountDue = finalAmount - prepaidAmount;
        OffsetDateTime now = OffsetDateTime.now();

        item.setStatus(BookingStatus.CHECKED_OUT);

        if (amountDue < 0) {
            long refundAmount = Math.abs(amountDue);

            PaymentTransactionEntity refundTxn = PaymentTransactionEntity.builder()
                    .id(UUID.randomUUID())
                    .bookingItem(item)
                    .bookingInvite(null)
                    .provider(PaymentProvider.VNPAY)
                    .transactionType(PaymentTransactionType.REFUND)
                    .txnRef("RF" + System.currentTimeMillis())
                    .amount(refundAmount)
                    .status(PaymentTransactionStatus.PAID)
                    .orderInfo("Refund for booking item " + item.getId())
                    .paidAt(now)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            paymentTransactionRepository.save(refundTxn);

            item.setPaymentStatus(PaymentStatus.PAID);
            item.setStatus(BookingStatus.COMPLETED);
            bookingItemRepository.save(item);

            return CheckoutSettlementResponse.builder()
                    .finalAmount(finalAmount)
                    .prepaidAmount(prepaidAmount)
                    .refundAmount(refundAmount)
                    .remainingAmount(0)
                    .settlementStatus("COMPLETED")
                    .paymentUrl(null)
                    .build();
        }

        if (amountDue == 0) {
            item.setPaymentStatus(PaymentStatus.PAID);
            item.setStatus(BookingStatus.COMPLETED);
            bookingItemRepository.save(item);

            return CheckoutSettlementResponse.builder()
                    .finalAmount(finalAmount)
                    .prepaidAmount(prepaidAmount)
                    .refundAmount(0)
                    .remainingAmount(0)
                    .settlementStatus("COMPLETED")
                    .paymentUrl(null)
                    .build();
        }

        PaymentTransactionEntity existingPendingTxn = paymentTransactionRepository
                .findFirstByBookingItemIdAndTransactionTypeAndStatusOrderByCreatedAtDesc(
                        item.getId(),
                        PaymentTransactionType.FINAL_CHARGE,
                        PaymentTransactionStatus.PENDING
                )
                .orElse(null);

        item.setPaymentStatus(PaymentStatus.PENDING);
        bookingItemRepository.save(item);

        if (existingPendingTxn != null) {
            existingPendingTxn.setStatus(PaymentTransactionStatus.FAILED);
            existingPendingTxn.setUpdatedAt(now);
            paymentTransactionRepository.save(existingPendingTxn);
        }

        String txnRef = "FC" + System.currentTimeMillis();

        PaymentTransactionEntity chargeTxn = PaymentTransactionEntity.builder()
                .id(UUID.randomUUID())
                .bookingItem(item)
                .bookingInvite(null)
                .provider(PaymentProvider.VNPAY)
                .transactionType(PaymentTransactionType.FINAL_CHARGE)
                .txnRef(txnRef)
                .amount(amountDue)
                .status(PaymentTransactionStatus.PENDING)
                .orderInfo("Final charge for booking item " + item.getId())
                .createdAt(now)
                .updatedAt(now)
                .build();

        paymentTransactionRepository.save(chargeTxn);

        String paymentUrl = vnpayService.createPaymentUrl(
                txnRef,
                amountDue,
                chargeTxn.getOrderInfo(),
                clientIp
        );

        chargeTxn.setPaymentUrl(paymentUrl);
        paymentTransactionRepository.save(chargeTxn);

        return CheckoutSettlementResponse.builder()
                .finalAmount(finalAmount)
                .prepaidAmount(prepaidAmount)
                .refundAmount(0)
                .remainingAmount(amountDue)
                .settlementStatus("PENDING_PAYMENT")
                .paymentUrl(paymentUrl)
                .build();
    }

    private void validate(BookingItemEntity item, long finalAmount) {
        if (item.getCancelledAt() != null) {
            throw new BadRequestException("BOOKING_CANCELLED", "Booking item has been cancelled");
        }

        if (finalAmount < 0) {
            throw new BadRequestException("INVALID_FINAL_AMOUNT", "Final amount must be greater than or equal to zero");
        }

        if (item.getStatus() != BookingStatus.CHECKED_IN
                && item.getStatus() != BookingStatus.IN_PLAY
                && item.getStatus() != BookingStatus.CHECKED_OUT) {
            throw new BadRequestException(
                    "INVALID_BOOKING_ITEM_STATUS",
                    "Booking item is not ready for settlement"
            );
        }
    }

    private long resolveCollectedAmount(UUID bookingItemId) {
        List<PaymentTransactionEntity> txns =
                paymentTransactionRepository.findByBookingItemIdAndStatus(
                        bookingItemId,
                        PaymentTransactionStatus.PAID
                );

        return txns.stream()
                .filter(txn -> txn.getTransactionType() == PaymentTransactionType.DEPOSIT
                        || txn.getTransactionType() == PaymentTransactionType.INVITE_SHARE
                        || txn.getTransactionType() == PaymentTransactionType.FINAL_CHARGE)
                .mapToLong(PaymentTransactionEntity::getAmount)
                .sum();
    }
}

package com.badmintonclub.modules.schedules.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.domain.model.BookingOrderStatus;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingOrderRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentProvider;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AutoCancelLateCheckInProcessor {

    private static final String AUTO_CANCEL_REASON = "AUTO_CANCEL_LATE_CHECKIN_OVER_15_MIN";
    private static final BigDecimal REFUND_RATE = new BigDecimal("0.90");

    private final BookingItemRepository bookingItemRepository;
    private final BookingOrderRepository bookingOrderRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processItem(UUID bookingItemId) {
        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item not found"));

        if (!isEligible(item)) {
            return;
        }

        OffsetDateTime now = OffsetDateTime.now();
        if (item.getStartTime().plusMinutes(15).isAfter(now)) {
            return;
        }

        item.setStatus(BookingStatus.CANCELLED);
        item.setCancelledAt(now);
        item.setCancellationReason(AUTO_CANCEL_REASON);

        long paidAmount = resolveNetPaidAmount(item.getId());
        if (paidAmount > 0) {
            long refundAmount = calculateRefundAmount(paidAmount);
            long penaltyAmount = paidAmount - refundAmount;

            PaymentTransactionEntity refundTxn = PaymentTransactionEntity.builder()
                    .id(UUID.randomUUID())
                    .bookingItem(item)
                    .provider(PaymentProvider.VNPAY)
                    .transactionType(PaymentTransactionType.REFUND)
                    .txnRef("RF-AUTO-" + System.currentTimeMillis())
                    .amount(refundAmount)
                    .status(PaymentTransactionStatus.PAID)
                    .orderInfo("Auto refund for booking item " + item.getId()
                            + "; penalty retained=" + penaltyAmount)
                    .paidAt(now)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();

            paymentTransactionRepository.save(refundTxn);
            item.setPaymentStatus(PaymentStatus.PAID);
        } else {
            item.setPaymentStatus(PaymentStatus.UNPAID);
        }

        bookingItemRepository.save(item);

        BookingOrderEntity order = item.getBookingOrder();
        boolean orderChanged = recalculateOrderStatus(order, now);
        if (orderChanged) {
            bookingOrderRepository.save(order);
        }
    }

    private boolean isEligible(BookingItemEntity item) {
        BookingOrderEntity order = item.getBookingOrder();

        return item.getCancelledAt() == null
                && order != null
                && order.getCancelledAt() == null
                && item.getStatus() == BookingStatus.CONFIRMED
                && item.getPaymentStatus() == PaymentStatus.PAID
                && (order.getStatus() == BookingOrderStatus.CONFIRMED
                    || order.getStatus() == BookingOrderStatus.PARTIAL);
    }

    private boolean recalculateOrderStatus(BookingOrderEntity order, OffsetDateTime now) {
        BookingOrderStatus oldStatus = order.getStatus();

        long activeItems = bookingItemRepository.countActiveItemsByOrderId(
                order.getId(),
                List.of(
                        BookingStatus.CANCELLED,
                        BookingStatus.REJECTED,
                        BookingStatus.COMPLETED
                )
        );

        if (activeItems == 0) {
            order.setStatus(BookingOrderStatus.CANCELLED);
            order.setCancelledAt(now);
            order.setCancellationReason(AUTO_CANCEL_REASON);
            return oldStatus != order.getStatus();
        }

        boolean hasCancelled = bookingItemRepository.existsByBookingOrderIdAndStatus(
                order.getId(),
                BookingStatus.CANCELLED
        );

        if (hasCancelled && oldStatus != BookingOrderStatus.PARTIAL) {
            order.setStatus(BookingOrderStatus.PARTIAL);
            return true;
        }

        return false;
    }

    private long resolveNetPaidAmount(UUID bookingItemId) {
        long depositPaid = paymentTransactionRepository
                .findByBookingItemIdAndTransactionTypeAndStatus(
                        bookingItemId,
                        PaymentTransactionType.DEPOSIT,
                        PaymentTransactionStatus.PAID
                )
                .stream()
                .mapToLong(PaymentTransactionEntity::getAmount)
                .sum();

        long finalChargePaid = paymentTransactionRepository
                .findByBookingItemIdAndTransactionTypeAndStatus(
                        bookingItemId,
                        PaymentTransactionType.FINAL_CHARGE,
                        PaymentTransactionStatus.PAID
                )
                .stream()
                .mapToLong(PaymentTransactionEntity::getAmount)
                .sum();

        long refunded = paymentTransactionRepository
                .findByBookingItemIdAndTransactionTypeAndStatus(
                        bookingItemId,
                        PaymentTransactionType.REFUND,
                        PaymentTransactionStatus.PAID
                )
                .stream()
                .mapToLong(PaymentTransactionEntity::getAmount)
                .sum();

        return Math.max(depositPaid + finalChargePaid - refunded, 0);
    }

    private long calculateRefundAmount(long paidAmount) {
        return BigDecimal.valueOf(paidAmount)
                .multiply(REFUND_RATE)
                .setScale(0, RoundingMode.DOWN)
                .longValue();
    }
}
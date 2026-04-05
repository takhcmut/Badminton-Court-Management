package com.badmintonclub.modules.schedules.application;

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
import com.badmintonclub.modules.payment.application.PaymentCheckinEligibilityService;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AutoCancelUnpaidDepositProcessor {

    private static final String AUTO_CANCEL_REASON = "AUTO_CANCEL_UNPAID_DEPOSIT_OVERDUE";

    private static final long MAX_DEPOSIT_PAYMENT_HOURS = 12L;
    private static final long DEPOSIT_BEFORE_START_MINUTES = 30L;
    private static final long MIN_PAYMENT_GRACE_MINUTES = 15L;

    private final BookingItemRepository bookingItemRepository;
    private final BookingOrderRepository bookingOrderRepository;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processItem(UUID bookingItemId) {
        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item not found"));

        if (!isEligible(item)) {
            return;
        }

        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime paymentDeadline = resolvePaymentDeadline(item);

        if (paymentDeadline == null || now.isBefore(paymentDeadline)) {
            return;
        }

        item.setStatus(BookingStatus.CANCELLED);
        item.setCancelledAt(now);
        item.setCancellationReason(AUTO_CANCEL_REASON);
        item.setPaymentStatus(PaymentStatus.CANCELLED);
        bookingItemRepository.save(item);

        BookingOrderEntity order = item.getBookingOrder();
        if (order != null && recalculateOrderStatus(order, now)) {
            bookingOrderRepository.save(order);
        }
    }

    private boolean isEligible(BookingItemEntity item) {
        BookingOrderEntity order = item.getBookingOrder();

        return item.getCancelledAt() == null
                && item.getStatus() == BookingStatus.CONFIRMED
                && item.getApprovedAt() != null
                && item.getStartTime() != null
                // this file only processes unpaid deposit
                && !paymentCheckinEligibilityService.hasPaidDeposit(item.getId())
                && order != null
                && order.getCancelledAt() == null
                && (order.getStatus() == BookingOrderStatus.CONFIRMED
                || order.getStatus() == BookingOrderStatus.PARTIAL);
    }

    private OffsetDateTime resolvePaymentDeadline(BookingItemEntity item) {
        OffsetDateTime approvedAt = item.getApprovedAt();
        OffsetDateTime startTime = item.getStartTime();

        if (approvedAt == null || startTime == null) {
            return null;
        }

        OffsetDateTime maxByApproval = approvedAt.plusHours(MAX_DEPOSIT_PAYMENT_HOURS);
        OffsetDateTime latestBeforeStart = startTime.minusMinutes(DEPOSIT_BEFORE_START_MINUTES);
        OffsetDateTime minimumGrace = approvedAt.plusMinutes(MIN_PAYMENT_GRACE_MINUTES);

        OffsetDateTime deadline = maxByApproval.isBefore(latestBeforeStart)
                ? maxByApproval
                : latestBeforeStart;

        return deadline.isBefore(minimumGrace) ? minimumGrace : deadline;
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
            return oldStatus != BookingOrderStatus.CANCELLED;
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
}
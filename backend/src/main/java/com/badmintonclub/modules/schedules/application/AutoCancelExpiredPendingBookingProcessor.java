package com.badmintonclub.modules.schedules.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.application.BookingBlockingService;
import com.badmintonclub.modules.booking.domain.model.BookingOrderStatus;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingOrderRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AutoCancelExpiredPendingBookingProcessor {

    private static final String AUTO_CANCEL_REASON = "AUTO_CANCEL_PENDING_PAYMENT_EXPIRED";

    private final BookingItemRepository bookingItemRepository;
    private final BookingOrderRepository bookingOrderRepository;
    private final BookingBlockingService bookingBlockingService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processItem(UUID bookingItemId) {
        BookingItemEntity item = bookingItemRepository.findByIdForUpdate(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item not found"));

        if (!isEligible(item)) {
            return;
        }

        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime createdAt = item.getCreatedAt();
        if (createdAt == null) {
            return;
        }

        if (createdAt.plusMinutes(BookingBlockingService.PENDING_PAYMENT_HOLD_MINUTES).isAfter(now)) {
            return;
        }

        if (bookingBlockingService.isBlocking(item)) {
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
                && item.getStatus() == BookingStatus.PENDING
                && order != null
                && order.getCancelledAt() == null
                && (order.getStatus() == BookingOrderStatus.PENDING
                || order.getStatus() == BookingOrderStatus.CONFIRMED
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

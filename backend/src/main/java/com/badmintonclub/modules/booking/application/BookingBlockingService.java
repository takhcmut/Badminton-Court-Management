package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingBlockingService {

    // Keep this in sync with VNPAY URL expiry window (see VnpayService.PAYMENT_URL_EXPIRY_MINUTES).
    public static final long PENDING_PAYMENT_HOLD_MINUTES = 15L;

    private static final Set<BookingStatus> HARD_BLOCKING_STATUSES = Set.of(
            BookingStatus.CONFIRMED,
            BookingStatus.CHECKED_IN,
            BookingStatus.IN_PLAY
    );

    private final PaymentTransactionRepository paymentTransactionRepository;

    public List<BookingItemEntity> filterBlocking(List<BookingItemEntity> items) {
        if (items == null || items.isEmpty()) {
            return new ArrayList<>();
        }

        List<BookingItemEntity> blocking = new ArrayList<>();
        for (BookingItemEntity item : items) {
            if (isBlocking(item)) {
                blocking.add(item);
            }
        }
        return blocking;
    }

    public boolean isBlocking(BookingItemEntity item) {
        if (item == null || item.getStatus() == null) {
            return false;
        }

        if (HARD_BLOCKING_STATUSES.contains(item.getStatus())) {
            return true;
        }

        if (item.getStatus() != BookingStatus.PENDING) {
            return false;
        }

        UUID bookingItemId = item.getId();
        if (bookingItemId == null) {
            return false;
        }

        boolean hasPaidDeposit = paymentTransactionRepository.existsByBookingItemIdAndTransactionTypeAndStatus(
                bookingItemId,
                PaymentTransactionType.DEPOSIT,
                PaymentTransactionStatus.PAID
        );

        if (hasPaidDeposit) {
            return true;
        }

        return hasActivePendingDeposit(bookingItemId);
    }

    private boolean hasActivePendingDeposit(UUID bookingItemId) {
        PaymentTransactionEntity pending = paymentTransactionRepository
                .findFirstByBookingItemIdAndTransactionTypeAndStatusOrderByCreatedAtDesc(
                        bookingItemId,
                        PaymentTransactionType.DEPOSIT,
                        PaymentTransactionStatus.PENDING
                )
                .orElse(null);

        if (pending == null || !hasText(pending.getPaymentUrl())) {
            return false;
        }

        OffsetDateTime createdAt = pending.getCreatedAt();
        return createdAt != null
                && createdAt.plusMinutes(PENDING_PAYMENT_HOLD_MINUTES).isAfter(OffsetDateTime.now());
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}

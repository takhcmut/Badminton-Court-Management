package com.badmintonclub.modules.payment.application;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentCheckinEligibilityService {

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final BookingInviteRepository bookingInviteRepository;
    private final BookingParticipantRepository bookingParticipantRepository;

    public boolean hasPaidDeposit(UUID bookingItemId) {
        return paymentTransactionRepository.existsByBookingItemIdAndTransactionTypeAndStatus(
                bookingItemId,
                PaymentTransactionType.DEPOSIT,
                PaymentTransactionStatus.PAID
        );
    }

    public long countConfirmedParticipants(UUID bookingItemId) {
        long hostCount = bookingParticipantRepository.countByBookingItemIdAndIsHostTrueAndCancelledAtIsNull(bookingItemId);
        long confirmedInviteCount = bookingInviteRepository.countByBookingItemIdAndStatusAndCancelledAtIsNull(
                bookingItemId,
                BookingInviteStatus.ACCEPTED
        );
        return hostCount + confirmedInviteCount;
    }

    public long countConfirmedPaidParticipants(UUID bookingItemId) {
        return bookingInviteRepository.countByBookingItemIdAndStatusAndSharePaymentStatusAndCancelledAtIsNull(
                bookingItemId,
                BookingInviteStatus.ACCEPTED,
                PaymentStatus.PAID
        );
    }

    public long countSecuredBookingParticipants(UUID bookingItemId) {
        long hostCount = hasPaidDeposit(bookingItemId)
                ? bookingParticipantRepository.countByBookingItemIdAndIsHostTrueAndCancelledAtIsNull(bookingItemId)
                : 0L;

        return hostCount + countConfirmedPaidParticipants(bookingItemId);
    }

    public long countUnpaidRequiredInviteShares(UUID bookingItemId) {
        long confirmedInviteCount = bookingInviteRepository.countByBookingItemIdAndStatusAndCancelledAtIsNull(
                bookingItemId,
                BookingInviteStatus.ACCEPTED
        );

        long confirmedPaidInviteCount = countConfirmedPaidParticipants(bookingItemId);
        return Math.max(confirmedInviteCount - confirmedPaidInviteCount, 0L);
    }

    public boolean hasUnpaidRequiredInviteShares(UUID bookingItemId) {
        return countUnpaidRequiredInviteShares(bookingItemId) > 0;
    }

    public boolean hasAnyUnpaidRequiredPayment(UUID bookingItemId) {
        return !hasPaidDeposit(bookingItemId)
                || hasUnpaidRequiredInviteShares(bookingItemId);
    }

    public boolean canCheckIn(UUID bookingItemId) {
        return !hasAnyUnpaidRequiredPayment(bookingItemId);
    }
}

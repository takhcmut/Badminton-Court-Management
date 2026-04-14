package com.badmintonclub.modules.schedules.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.modules.booking.application.BookingBlockingService;
import com.badmintonclub.modules.booking.application.BookingItemQueryService;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingAutoCancelRecoveryService {

    private final BookingItemQueryService bookingItemQueryService;
    private final BookingInviteRepository bookingInviteRepository;
    private final AutoCancelLateCheckInProcessor autoCancelLateCheckInProcessor;
    private final AutoCancelUnpaidDepositProcessor autoCancelUnpaidDepositProcessor;
    private final AutoCancelExpiredPendingBookingProcessor autoCancelExpiredPendingBookingProcessor;
    private final AutoCancelExpiredShareParticipationProcessor autoCancelExpiredShareParticipationProcessor;

    public void recoverExpiredBookings() {
        OffsetDateTime now = OffsetDateTime.now();

        recoverLateCheckIns(now);
        recoverUnpaidDeposits(now);
        recoverExpiredPendingBookings(now);
        recoverExpiredShareParticipations(now);
    }

    private void recoverLateCheckIns(OffsetDateTime now) {
        OffsetDateTime cutoff = now.minusMinutes(15);
        List<UUID> itemIds = bookingItemQueryService.findLateCheckInItemIds(cutoff);
        itemIds.forEach(autoCancelLateCheckInProcessor::processItem);
    }

    private void recoverUnpaidDeposits(OffsetDateTime now) {
        OffsetDateTime approvalCutoff = now.minusMinutes(15);
        List<UUID> itemIds = bookingItemQueryService.findUnpaidDepositCandidateItemIds(approvalCutoff);
        itemIds.forEach(autoCancelUnpaidDepositProcessor::processItem);
    }

    private void recoverExpiredPendingBookings(OffsetDateTime now) {
        OffsetDateTime cutoff = now.minusMinutes(BookingBlockingService.PENDING_PAYMENT_HOLD_MINUTES);
        List<UUID> itemIds = bookingItemQueryService.findExpiredPendingItemIds(cutoff);
        itemIds.forEach(autoCancelExpiredPendingBookingProcessor::processItem);
    }

    private void recoverExpiredShareParticipations(OffsetDateTime now) {
        List<BookingInviteEntity> invites = bookingInviteRepository.findExpiredConfirmedInvites(
                BookingInviteStatus.ACCEPTED,
                now,
                List.of(PaymentStatus.UNPAID, PaymentStatus.PENDING, PaymentStatus.FAILED)
        );

        invites.stream()
                .map(BookingInviteEntity::getId)
                .forEach(autoCancelExpiredShareParticipationProcessor::processParticipation);
    }
}

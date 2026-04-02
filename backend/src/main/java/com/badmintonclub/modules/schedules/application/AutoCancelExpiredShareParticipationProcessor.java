package com.badmintonclub.modules.schedules.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AutoCancelExpiredShareParticipationProcessor {

    private static final String AUTO_CANCEL_REASON = "AUTO_CANCEL_SHARE_PAYMENT_OVERDUE";

    private final BookingInviteRepository bookingInviteRepository;
    private final BookingParticipantRepository bookingParticipantRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processParticipation(UUID participationId) {
        BookingInviteEntity invite = bookingInviteRepository.findByIdForUpdate(participationId)
                .orElseThrow(() -> new NotFoundException("BOOKING_PARTICIPATION_NOT_FOUND", "Participation not found"));

        if (invite.getCancelledAt() != null
                || invite.getStatus() != BookingInviteStatus.ACCEPTED
                || invite.getPaymentDueAt() == null
                || invite.getPaymentDueAt().isAfter(OffsetDateTime.now())
                || invite.getSharePaymentStatus() == PaymentStatus.PAID) {
            return;
        }

        OffsetDateTime now = OffsetDateTime.now();
        invite.setStatus(BookingInviteStatus.CANCELLED);
        invite.setCancelledAt(now);
        invite.setCancellationReason(AUTO_CANCEL_REASON);
        invite.setSharePaymentStatus(PaymentStatus.CANCELLED);
        bookingInviteRepository.save(invite);

        List<BookingParticipantEntity> participants = bookingParticipantRepository
                .findByJoinedByInviteIdAndCancelledAtIsNull(invite.getId());

        for (BookingParticipantEntity participant : participants) {
            participant.setCancelledAt(now);
            participant.setCancellationReason(AUTO_CANCEL_REASON);
        }

        if (!participants.isEmpty()) {
            bookingParticipantRepository.saveAll(participants);
        }
    }
}

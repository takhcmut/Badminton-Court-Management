package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.domain.model.BookingParticipantSource;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ResolveOwnBookingParticipation {

    private final BookingInviteRepository bookingInviteRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;

    @Transactional
    public Map<String, Object> selfReject(UUID participationId, UUID currentUserId, String reason) {
        BookingInviteEntity invite = loadOwnedParticipation(participationId, currentUserId);

        if (invite.getSource() != BookingParticipantSource.HOST_INVITED) {
            throw new BadRequestException("INVALID_PARTICIPATION_SOURCE", "Only host invites can be self-rejected");
        }

        if (invite.getStatus() != BookingInviteStatus.PENDING) {
            throw new BadRequestException("INVALID_PARTICIPATION_STATUS", "Only pending invite can be rejected");
        }

        invite.setStatus(BookingInviteStatus.DECLINED);
        invite.setDeclinedAt(OffsetDateTime.now());
        invite.setRejectionReason(reason);
        bookingInviteRepository.save(invite);
        return buildResult(invite);
    }

    @Transactional
    public Map<String, Object> selfCancel(UUID participationId, UUID currentUserId, String reason) {
        BookingInviteEntity invite = loadOwnedParticipation(participationId, currentUserId);

        boolean isPendingPublicJoin = invite.getSource() == BookingParticipantSource.PUBLIC_JOIN
                && invite.getStatus() == BookingInviteStatus.PENDING;
        boolean isAcceptedHostInvite = invite.getSource() == BookingParticipantSource.HOST_INVITED
                && invite.getStatus() == BookingInviteStatus.ACCEPTED;

        if (!isPendingPublicJoin && !isAcceptedHostInvite) {
            throw new BadRequestException(
                    "INVALID_PARTICIPATION_SOURCE",
                    "Only pending public requests or accepted host invitations can be self-cancelled"
            );
        }

        if (invite.getSharePaymentStatus() == PaymentStatus.PAID) {
            throw new BadRequestException(
                    "PAID_PARTICIPATION_CANNOT_BE_CANCELLED",
                    "Paid participation can no longer be cancelled"
            );
        }

        OffsetDateTime now = OffsetDateTime.now();
        invite.setStatus(BookingInviteStatus.CANCELLED);
        invite.setCancelledAt(now);
        invite.setCancellationReason(reason);
        if (invite.getSharePaymentStatus() != PaymentStatus.PAID) {
            invite.setSharePaymentStatus(PaymentStatus.CANCELLED);
        }

        List<PaymentTransactionEntity> pendingTransactions = paymentTransactionRepository
                .findByBookingInviteIdAndTransactionTypeAndStatus(
                        invite.getId(),
                        PaymentTransactionType.INVITE_SHARE,
                        PaymentTransactionStatus.PENDING
                );

        for (PaymentTransactionEntity transaction : pendingTransactions) {
            transaction.setStatus(PaymentTransactionStatus.CANCELLED);
        }

        List<BookingParticipantEntity> participants = bookingParticipantRepository
                .findByJoinedByInviteIdAndCancelledAtIsNull(invite.getId());

        for (BookingParticipantEntity participant : participants) {
            participant.setCancelledAt(now);
            participant.setCancellationReason(reason != null ? reason : "PARTICIPATION_CANCELLED_BY_USER");
        }

        bookingInviteRepository.save(invite);
        if (!pendingTransactions.isEmpty()) {
            paymentTransactionRepository.saveAll(pendingTransactions);
        }
        if (!participants.isEmpty()) {
            bookingParticipantRepository.saveAll(participants);
        }

        return buildResult(invite);
    }

    private BookingInviteEntity loadOwnedParticipation(UUID participationId, UUID currentUserId) {
        BookingInviteEntity invite = bookingInviteRepository.findByIdForUpdate(participationId)
                .orElseThrow(() -> new NotFoundException("BOOKING_PARTICIPATION_NOT_FOUND", "Participation not found"));

        if (invite.getInvitedUser() == null || !invite.getInvitedUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("FORBIDDEN_PARTICIPATION_ACTION", "You cannot manage this participation");
        }

        return invite;
    }

    private Map<String, Object> buildResult(BookingInviteEntity invite) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("participationId", invite.getId());
        result.put("bookingItemId", invite.getBookingItem().getId());
        result.put("status", invite.getStatus().name());
        return result;
    }
}

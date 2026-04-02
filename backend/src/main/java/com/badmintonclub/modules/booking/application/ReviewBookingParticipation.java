package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.domain.model.BookingParticipantSource;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemRepresentativeEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepresentativeRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.application.PaymentCheckinEligibilityService;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionStatus;
import com.badmintonclub.modules.payment.domain.model.PaymentTransactionType;
import com.badmintonclub.modules.payment.infrastructure.persistence.entity.PaymentTransactionEntity;
import com.badmintonclub.modules.payment.infrastructure.persistence.jpa.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReviewBookingParticipation {

    private static final long SHARE_PAYMENT_TIMEOUT_HOURS = 2L;
    private static final long SHARE_PAYMENT_GRACE_MINUTES = 15L;
    private static final long SHARE_PAYMENT_BEFORE_START_MINUTES = 30L;

    private final BookingInviteRepository bookingInviteRepository;
    private final BookingItemRepository bookingItemRepository;
    private final BookingItemRepresentativeRepository bookingItemRepresentativeRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;
    private final UserRepository userRepository;

    @Transactional
    public Map<String, Object> confirm(UUID participationId, UUID currentUserId) {
        BookingInviteEntity initial = bookingInviteRepository.findById(participationId)
                .orElseThrow(() -> new NotFoundException("BOOKING_PARTICIPATION_NOT_FOUND", "Participation not found"));

        BookingItemEntity item = bookingItemRepository.findByIdForUpdate(initial.getBookingItem().getId())
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item not found"));

        BookingInviteEntity invite = bookingInviteRepository.findByIdForUpdate(participationId)
                .orElseThrow(() -> new NotFoundException("BOOKING_PARTICIPATION_NOT_FOUND", "Participation not found"));

        UserEntity actor = requireRepresentative(item.getId(), currentUserId);

        if (invite.getSource() != BookingParticipantSource.PUBLIC_JOIN) {
            throw new BadRequestException(
                    "INVITED_USER_CONFIRMATION_REQUIRED",
                    "Host-created invitations must be accepted by the invited user"
            );
        }

        if (invite.getCancelledAt() != null) {
            throw new BadRequestException("PARTICIPATION_CANCELLED", "Participation has already been cancelled");
        }

        if (invite.getStatus() != BookingInviteStatus.PENDING) {
            throw new BadRequestException("INVALID_PARTICIPATION_STATUS", "Only pending participation can be confirmed");
        }

        int targetPlayerCount = item.getTargetPlayerCount() == null ? 0 : item.getTargetPlayerCount();
        if (targetPlayerCount <= 0) {
            throw new BadRequestException("TARGET_PLAYER_COUNT_REQUIRED", "Target player count is required");
        }

        long confirmedCount = paymentCheckinEligibilityService.countConfirmedParticipants(item.getId());
        if (confirmedCount >= targetPlayerCount) {
            throw new ConflictException(
                    "SESSION_CAPACITY_REACHED",
                    "Session capacity has already been reached",
                    Map.of(
                            "confirmedCount", confirmedCount,
                            "targetPlayerCount", targetPlayerCount
                    )
            );
        }

        OffsetDateTime now = OffsetDateTime.now();
        invite.setStatus(BookingInviteStatus.ACCEPTED);
        invite.setAcceptedAt(now);
        invite.setDeclinedAt(null);
        invite.setConfirmedByUser(actor);
        invite.setRejectedByUser(null);
        invite.setRejectionReason(null);

        boolean paymentRequired = item.getShareAmount() != null && item.getShareAmount().signum() > 0;
        if (paymentRequired) {
            invite.setSharePaymentStatus(PaymentStatus.UNPAID);
            invite.setPaymentDueAt(resolveSharePaymentDeadline(item, now));
        } else {
            invite.setSharePaymentStatus(PaymentStatus.PAID);
            invite.setPaymentDueAt(null);
        }

        ensureParticipantRow(invite);
        bookingInviteRepository.save(invite);
        return buildActionResult(invite, item);
    }

    @Transactional
    public Map<String, Object> reject(UUID participationId, UUID currentUserId, String reason) {
        BookingInviteEntity invite = bookingInviteRepository.findByIdForUpdate(participationId)
                .orElseThrow(() -> new NotFoundException("BOOKING_PARTICIPATION_NOT_FOUND", "Participation not found"));

        UserEntity actor = requireRepresentative(invite.getBookingItem().getId(), currentUserId);

        if (invite.getSource() != BookingParticipantSource.PUBLIC_JOIN) {
            throw new BadRequestException(
                    "INVITED_USER_DECISION_REQUIRED",
                    "Host-created invitations can only be rejected by the invited user"
            );
        }

        if (invite.getCancelledAt() != null) {
            throw new BadRequestException("PARTICIPATION_CANCELLED", "Participation has already been cancelled");
        }

        if (invite.getStatus() != BookingInviteStatus.PENDING) {
            throw new BadRequestException("INVALID_PARTICIPATION_STATUS", "Only pending participation can be rejected");
        }

        OffsetDateTime now = OffsetDateTime.now();
        invite.setStatus(BookingInviteStatus.DECLINED);
        invite.setDeclinedAt(now);
        invite.setRejectedByUser(actor);
        invite.setRejectionReason(reason);
        bookingInviteRepository.save(invite);

        return buildActionResult(invite, invite.getBookingItem());
    }

    @Transactional
    public Map<String, Object> cancel(UUID participationId, UUID currentUserId, String reason) {
        BookingInviteEntity invite = bookingInviteRepository.findByIdForUpdate(participationId)
                .orElseThrow(() -> new NotFoundException("BOOKING_PARTICIPATION_NOT_FOUND", "Participation not found"));

        UserEntity actor = requireRepresentative(invite.getBookingItem().getId(), currentUserId);

        if (invite.getCancelledAt() != null || invite.getStatus() == BookingInviteStatus.CANCELLED) {
            throw new BadRequestException("PARTICIPATION_ALREADY_CANCELLED", "Participation has already been cancelled");
        }

        if (invite.getStatus() != BookingInviteStatus.PENDING && invite.getStatus() != BookingInviteStatus.ACCEPTED) {
            throw new BadRequestException("INVALID_PARTICIPATION_STATUS", "Only pending or confirmed participation can be cancelled");
        }

        if (invite.getSource() == BookingParticipantSource.PUBLIC_JOIN
                && invite.getStatus() == BookingInviteStatus.PENDING) {
            throw new BadRequestException(
                    "REQUEST_REVIEW_REQUIRED",
                    "Pending public join requests must be confirmed or rejected by the host"
            );
        }

        if (invite.getSharePaymentStatus() == PaymentStatus.PAID) {
            throw new BadRequestException(
                    "PAID_PARTICIPATION_CANNOT_BE_CANCELLED",
                    "Paid participation cannot be cancelled from this flow"
            );
        }

        cancelInvite(invite, actor, reason);
        return buildActionResult(invite, invite.getBookingItem());
    }

    private UserEntity requireRepresentative(UUID bookingItemId, UUID currentUserId) {
        BookingItemRepresentativeEntity representative = bookingItemRepresentativeRepository
                .findByBookingItemId(bookingItemId)
                .orElseThrow(() -> new BadRequestException(
                        "BOOKING_REPRESENTATIVE_NOT_FOUND",
                        "Booking item has no representative"
                ));

        if (representative.getRepresentativeUser() == null
                || !representative.getRepresentativeUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("FORBIDDEN_PARTICIPATION_REVIEW", "Only representative can review participation");
        }

        return userRepository.findById(currentUserId)
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "Current user does not exist"));
    }

    private OffsetDateTime resolveSharePaymentDeadline(BookingItemEntity item, OffsetDateTime confirmedAt) {
        OffsetDateTime minimumGrace = confirmedAt.plusMinutes(SHARE_PAYMENT_GRACE_MINUTES);
        OffsetDateTime byTimeout = confirmedAt.plusHours(SHARE_PAYMENT_TIMEOUT_HOURS);
        OffsetDateTime startCutoff = item.getStartTime() != null
                ? item.getStartTime().minusMinutes(SHARE_PAYMENT_BEFORE_START_MINUTES)
                : byTimeout;

        OffsetDateTime deadline = byTimeout.isBefore(startCutoff) ? byTimeout : startCutoff;
        return deadline.isBefore(minimumGrace) ? minimumGrace : deadline;
    }

    private void ensureParticipantRow(BookingInviteEntity invite) {
        bookingParticipantRepository
                .findFirstByBookingItemIdAndUserIdOrderByCreatedAtDesc(
                        invite.getBookingItem().getId(),
                        invite.getInvitedUser().getId()
                )
                .ifPresentOrElse(existing -> {
                    if (existing.getCancelledAt() == null) {
                        return;
                    }

                    existing.setJoinedByInviteId(invite.getId());
                    existing.setHost(false);
                    existing.setCancelledAt(null);
                    existing.setCancellationReason(null);
                    bookingParticipantRepository.save(existing);
                }, () -> {
                    BookingParticipantEntity participant = BookingParticipantEntity.builder()
                            .bookingItem(invite.getBookingItem())
                            .user(invite.getInvitedUser())
                            .joinedByInviteId(invite.getId())
                            .isHost(false)
                            .build();

                    bookingParticipantRepository.save(participant);
                });
    }

    private void cancelInvite(BookingInviteEntity invite, UserEntity actor, String reason) {
        OffsetDateTime now = OffsetDateTime.now();

        invite.setStatus(BookingInviteStatus.CANCELLED);
        invite.setCancelledAt(now);
        invite.setCancelledByUser(actor);
        invite.setCancellationReason(reason);
        if (invite.getSharePaymentStatus() != PaymentStatus.PAID) {
            invite.setSharePaymentStatus(PaymentStatus.CANCELLED);
        }

        List<BookingParticipantEntity> participants = bookingParticipantRepository
                .findByJoinedByInviteIdAndCancelledAtIsNull(invite.getId());

        for (BookingParticipantEntity participant : participants) {
            participant.setCancelledAt(now);
            participant.setCancellationReason(reason != null ? reason : "PARTICIPATION_CANCELLED");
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

        bookingInviteRepository.save(invite);
        if (!participants.isEmpty()) {
            bookingParticipantRepository.saveAll(participants);
        }
        if (!pendingTransactions.isEmpty()) {
            paymentTransactionRepository.saveAll(pendingTransactions);
        }
    }

    private Map<String, Object> buildActionResult(BookingInviteEntity invite, BookingItemEntity item) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("participationId", invite.getId());
        result.put("bookingItemId", item.getId());
        result.put("status", invite.getStatus().name());
        result.put("sharePaymentStatus", invite.getSharePaymentStatus() != null ? invite.getSharePaymentStatus().name() : null);
        result.put("paymentDueAt", invite.getPaymentDueAt());
        result.put("confirmedCount", paymentCheckinEligibilityService.countConfirmedParticipants(item.getId()));
        result.put("confirmedPaidCount", paymentCheckinEligibilityService.countConfirmedPaidParticipants(item.getId()));
        result.put("securedBookingCount", paymentCheckinEligibilityService.countSecuredBookingParticipants(item.getId()));
        return result;
    }
}

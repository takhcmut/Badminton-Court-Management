package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.booking.RespondBookingInviteRequest;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteAcceptedEvent;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteDeclinedEvent;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.domain.dto.RespondBookingInviteResult;
import com.badmintonclub.modules.booking.domain.model.BookingParticipantSource;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RespondBookingInvite {

    private static final long SHARE_PAYMENT_TIMEOUT_HOURS = 2L;
    private static final long SHARE_PAYMENT_GRACE_MINUTES = 15L;
    private static final long SHARE_PAYMENT_BEFORE_START_MINUTES = 30L;

    private final BookingInviteRepository bookingInviteRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public RespondBookingInviteResult execute(
            UUID inviteId,
            UUID currentUserId,
            RespondBookingInviteRequest request,
            String clientIp
    ) {
        if (request == null) {
            throw new BadRequestException("INVALID_REQUEST", "Request must not be null");
        }

        if (currentUserId == null) {
            throw new BadRequestException("UNAUTHORIZED", "Current user is required");
        }

        BookingInviteEntity invite = bookingInviteRepository.findById(inviteId)
                .orElseThrow(() -> new NotFoundException("BOOKING_INVITE_NOT_FOUND", "Invite does not exist"));

        if (invite.getInvitedUser() == null || !invite.getInvitedUser().getId().equals(currentUserId)) {
            throw new BadRequestException("FORBIDDEN_INVITE_RESPONSE", "Only invited user can respond");
        }

        if (invite.getCancelledAt() != null || invite.getStatus() == BookingInviteStatus.CANCELLED) {
            throw new BadRequestException("INVITE_CANCELLED", "Invite has already been cancelled");
        }

        String action = request.getAction() == null ? "" : request.getAction().trim().toUpperCase();
        OffsetDateTime now = OffsetDateTime.now();

        return switch (action) {
            case "ACCEPT" -> acceptInvite(invite, now);
            case "DECLINE" -> {
                declineInvite(invite, now);
                yield new RespondBookingInviteResult(
                        invite.getId(),
                        "DECLINE",
                        false,
                        null,
                        BookingInviteStatus.DECLINED.name()
                );
            }
            default -> throw new BadRequestException("INVALID_INVITE_ACTION", "Action must be ACCEPT or DECLINE");
        };
    }

    private RespondBookingInviteResult acceptInvite(BookingInviteEntity invite, OffsetDateTime now) {
        if (invite.getSource() != BookingParticipantSource.HOST_INVITED) {
            throw new BadRequestException(
                    "HOST_CONFIRMATION_REQUIRED",
                    "Only host invitations can be accepted directly by the invited user"
            );
        }

        if (invite.getStatus() != BookingInviteStatus.PENDING) {
            throw new BadRequestException("INVALID_INVITE_STATUS", "Only pending invite can be accepted");
        }

        invite.setStatus(BookingInviteStatus.ACCEPTED);
        invite.setAcceptedAt(now);
        invite.setDeclinedAt(null);
        invite.setCancelledAt(null);
        invite.setCancellationReason(null);
        invite.setRejectionReason(null);

        boolean paymentRequired = requiresSharePayment(invite.getBookingItem());
        if (paymentRequired) {
            invite.setSharePaymentStatus(PaymentStatus.UNPAID);
            invite.setPaymentDueAt(resolveSharePaymentDeadline(invite.getBookingItem(), now));
        } else {
            invite.setSharePaymentStatus(PaymentStatus.PAID);
            invite.setPaymentDueAt(null);
        }

        ensureParticipantRow(invite);
        bookingInviteRepository.save(invite);

        domainEventBus.publish(new BookingInviteAcceptedEvent(
                invite.getId(),
                invite.getBookingItem().getId(),
                invite.getInvitedUser().getId(),
                now
        ));

        return new RespondBookingInviteResult(
                invite.getId(),
                "ACCEPT",
                paymentRequired,
                null,
                BookingInviteStatus.ACCEPTED.name()
        );
    }

    private void declineInvite(BookingInviteEntity invite, OffsetDateTime now) {
        if (invite.getSource() != BookingParticipantSource.HOST_INVITED) {
            throw new BadRequestException(
                    "INVALID_INVITE_SOURCE",
                    "Only host invitations can be declined by the invited user"
            );
        }

        if (invite.getStatus() != BookingInviteStatus.PENDING) {
            throw new BadRequestException("INVALID_INVITE_STATUS", "Only pending invite can be declined");
        }

        invite.setStatus(BookingInviteStatus.DECLINED);
        invite.setDeclinedAt(now);
        invite.setAcceptedAt(null);
        bookingInviteRepository.save(invite);

        domainEventBus.publish(new BookingInviteDeclinedEvent(
                invite.getId(),
                invite.getBookingItem().getId(),
                invite.getInvitedUser().getId(),
                now
        ));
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

    private boolean requiresSharePayment(BookingItemEntity item) {
        if (item == null) {
            return false;
        }

        if (item.getShareAmount() != null) {
            return item.getShareAmount().signum() > 0;
        }

        return item.getPrice() != null
                && item.getPrice().signum() > 0
                && item.getTargetPlayerCount() != null
                && item.getTargetPlayerCount() > 0;
    }

    private OffsetDateTime resolveSharePaymentDeadline(BookingItemEntity item, OffsetDateTime acceptedAt) {
        OffsetDateTime minimumGrace = acceptedAt.plusMinutes(SHARE_PAYMENT_GRACE_MINUTES);
        OffsetDateTime byTimeout = acceptedAt.plusHours(SHARE_PAYMENT_TIMEOUT_HOURS);
        OffsetDateTime startCutoff = item != null && item.getStartTime() != null
                ? item.getStartTime().minusMinutes(SHARE_PAYMENT_BEFORE_START_MINUTES)
                : byTimeout;

        OffsetDateTime deadline = byTimeout.isBefore(startCutoff) ? byTimeout : startCutoff;
        return deadline.isBefore(minimumGrace) ? minimumGrace : deadline;
    }
}

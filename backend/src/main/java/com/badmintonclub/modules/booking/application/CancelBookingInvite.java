package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteCancelledEvent;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CancelBookingInvite {

    private final BookingInviteRepository bookingInviteRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public void execute(UUID inviteId, UUID cancelledBy, String reason) {
        BookingInviteEntity invite = bookingInviteRepository.findById(inviteId)
                .orElseThrow(() -> new NotFoundException("BOOKING_INVITE_NOT_FOUND", "Invite does not exist"));

        if (invite.getStatus() != BookingInviteStatus.PENDING) {
            throw new BadRequestException("INVALID_INVITE_STATUS", "Only pending invite can be cancelled");
        }

        boolean isInviter = invite.getInvitedByUser().getId().equals(cancelledBy);
        boolean isInvited = invite.getInvitedUser().getId().equals(cancelledBy);

        if (!isInviter && !isInvited) {
            throw new BadRequestException("FORBIDDEN_CANCEL_INVITE", "You cannot cancel this invite");
        }

        OffsetDateTime now = OffsetDateTime.now();

        invite.setStatus(BookingInviteStatus.CANCELLED);
        invite.setCancelledAt(now);
        invite.setCancelledByUser(isInviter ? invite.getInvitedByUser() : invite.getInvitedUser());
        invite.setCancellationReason(reason);
        if (invite.getSharePaymentStatus() != PaymentStatus.PAID) {
            invite.setSharePaymentStatus(PaymentStatus.CANCELLED);
        }
        bookingInviteRepository.save(invite);

        domainEventBus.publish(new BookingInviteCancelledEvent(
                invite.getId(),
                invite.getBookingItem().getId(),
                invite.getInvitedUser().getId(),
                cancelledBy,
                reason,
                now
        ));
    }
}

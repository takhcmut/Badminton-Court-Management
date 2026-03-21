package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.ReviewBookingInviteRequest;
import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteApprovedEvent;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteRejectedEvent;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReviewBookingInvite {

    private final BookingInviteRepository bookingInviteRepository;
    private final UserRepository userRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public void execute(UUID inviteId, ReviewBookingInviteRequest request) {
        BookingInviteEntity invite = bookingInviteRepository.findById(inviteId)
                .orElseThrow(() -> new NotFoundException("BOOKING_INVITE_NOT_FOUND", "Invite does not exist"));

        if (invite.getStatus() != BookingInviteStatus.PENDING) {
            throw new BadRequestException("INVALID_INVITE_STATUS", "Only pending invite can be reviewed");
        }

        UserEntity reviewer = userRepository.findById(request.getReviewedByUserId())
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "Reviewer does not exist"));

        Court court = invite.getBookingOrder().getItems().stream()
                .findFirst()
                .map(x -> x.getCourt())
                .orElseThrow(() -> new BadRequestException("BOOKING_ORDER_EMPTY", "Booking order has no items"));

        boolean isCourtOwner = court.getOwnerUserId().equals(reviewer.getId());
        boolean isAdmin = reviewer.getGlobalRoles().stream().anyMatch(r -> r == GlobalRole.ADMIN);

        if (!isCourtOwner && !isAdmin) {
            throw new BadRequestException("FORBIDDEN_REVIEWER", "Only court owner or admin can review invite");
        }

        invite.setReviewedBy(reviewer);
        invite.setReviewedAt(OffsetDateTime.now());

        String action = request.getAction() == null ? "" : request.getAction().trim().toUpperCase();

        switch (action) {
            case "APPROVE" -> {
                invite.setStatus(BookingInviteStatus.APPROVED);
                bookingInviteRepository.save(invite);

                domainEventBus.publish(new BookingInviteApprovedEvent(
                        invite.getId(),
                        invite.getBookingOrder().getId(),
                        invite.getInvitedUser().getId(),
                        reviewer.getId(),
                        OffsetDateTime.now()
                ));
            }
            case "REJECT" -> {
                invite.setStatus(BookingInviteStatus.REJECTED);
                invite.setRejectionReason(request.getReason());
                bookingInviteRepository.save(invite);

                domainEventBus.publish(new BookingInviteRejectedEvent(
                        invite.getId(),
                        invite.getBookingOrder().getId(),
                        invite.getInvitedUser().getId(),
                        reviewer.getId(),
                        request.getReason(),
                        OffsetDateTime.now()
                ));
            }
            default -> throw new BadRequestException("INVALID_REVIEW_ACTION", "Action must be APPROVE or REJECT");
        }
    }
}
package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.booking.CreateBookingInviteRequest;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteRequestedEvent;
import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.domain.model.BookingParticipantSource;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemRepresentativeEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepresentativeRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreateBookingInvite {

    private final BookingItemRepository bookingItemRepository;
    private final BookingItemRepresentativeRepository bookingItemRepresentativeRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final BookingInviteRepository bookingInviteRepository;
    private final UserRepository userRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public UUID execute(UUID bookingItemId, UUID currentUserId, CreateBookingInviteRequest request) {
        if (request == null) {
            throw new BadRequestException("INVALID_REQUEST", "Request must not be null");
        }

        if (currentUserId == null) {
            throw new BadRequestException("UNAUTHORIZED", "Current user is required");
        }

        if (request.getInvitedUserId() == null) {
            throw new BadRequestException("INVITED_USER_REQUIRED", "Invited user is required");
        }

        if (currentUserId.equals(request.getInvitedUserId())) {
            throw new BadRequestException("CANNOT_INVITE_YOURSELF", "You cannot invite yourself");
        }

        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item does not exist"));

        if (item.getBookingOrder() == null || item.getBookingOrder().getBookedByUser() == null) {
            throw new BadRequestException("GUEST_BOOKING_NOT_ALLOWED", "Guest booking cannot invite participants");
        }

        if (item.getCancelledAt() != null || item.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("BOOKING_ITEM_CANCELLED", "Booking item has been cancelled");
        }

        if (item.getStatus() != BookingStatus.CONFIRMED
                && item.getStatus() != BookingStatus.CHECKED_IN
                && item.getStatus() != BookingStatus.IN_PLAY) {
            throw new BadRequestException(
                    "BOOKING_ITEM_NOT_AVAILABLE_FOR_INVITE",
                    "Participants can only be invited after booking item is confirmed"
            );
        }

        BookingItemRepresentativeEntity representative = bookingItemRepresentativeRepository
                .findByBookingItemId(bookingItemId)
                .orElseThrow(() -> new BadRequestException(
                        "BOOKING_REPRESENTATIVE_NOT_FOUND",
                        "Booking item has no representative"
                ));

        if (representative.getCancelledAt() != null) {
            throw new BadRequestException(
                    "BOOKING_REPRESENTATIVE_CANCELLED",
                    "Booking representative is no longer active"
            );
        }

        if (representative.getRepresentativeUser() == null
                || !representative.getRepresentativeUser().getId().equals(currentUserId)) {
            throw new BadRequestException("FORBIDDEN_INVITER", "Only representative can invite participants");
        }

        if (!Boolean.TRUE.equals(item.getPlayerCountLocked())) {
            throw new BadRequestException(
                    "PLAYER_COUNT_NOT_LOCKED",
                    "Player count must be locked before inviting participants"
            );
        }

        Integer targetPlayerCount = item.getTargetPlayerCount();
        if (targetPlayerCount == null || !List.of(2, 4, 6, 8).contains(targetPlayerCount)) {
            throw new BadRequestException(
                    "INVALID_TARGET_PLAYER_COUNT",
                    "Booking item target player count must be one of 2, 4, 6, 8"
            );
        }

        UUID invitedUserId = request.getInvitedUserId();

        UserEntity invitedUser = userRepository.findById(invitedUserId)
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "Invited user does not exist"));

        boolean alreadyParticipant = bookingParticipantRepository
                .existsByBookingItemIdAndUserIdAndCancelledAtIsNull(bookingItemId, invitedUser.getId());

        if (alreadyParticipant) {
            throw new ConflictException("BOOKING_PARTICIPANT_EXISTS", "User already joined this booking item");
        }

        boolean inviteExists = bookingInviteRepository
                .existsByBookingItemIdAndInvitedUserIdAndStatusInAndCancelledAtIsNull(
                        bookingItemId,
                        invitedUser.getId(),
                        List.of(BookingInviteStatus.PENDING, BookingInviteStatus.ACCEPTED)
                );

        if (inviteExists) {
            throw new ConflictException("BOOKING_INVITE_EXISTS", "Invite already exists");
        }

        BookingInviteEntity invite = BookingInviteEntity.builder()
                .bookingOrder(item.getBookingOrder())
                .bookingItem(item)
                .invitedUser(invitedUser)
                .invitedByUser(representative.getRepresentativeUser())
                .source(BookingParticipantSource.HOST_INVITED)
                .message(request.getMessage())
                .status(BookingInviteStatus.PENDING)
                .sharePaymentStatus(PaymentStatus.UNPAID)
                .build();

        BookingInviteEntity saved = bookingInviteRepository.save(invite);

        domainEventBus.publish(new BookingInviteRequestedEvent(
                saved.getId(),
                item.getId(),
                invitedUser.getId(),
                representative.getRepresentativeUser().getId(),
                OffsetDateTime.now()
        ));

        return saved.getId();
    }
}

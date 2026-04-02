package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ConflictException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.booking.CreatePublicJoinRequest;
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
public class CreatePublicJoinParticipation {

    private final BookingItemRepository bookingItemRepository;
    private final BookingItemRepresentativeRepository bookingItemRepresentativeRepository;
    private final BookingParticipantRepository bookingParticipantRepository;
    private final BookingInviteRepository bookingInviteRepository;
    private final UserRepository userRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public UUID execute(UUID bookingItemId, UUID currentUserId, CreatePublicJoinRequest request) {
        if (currentUserId == null) {
            throw new BadRequestException("UNAUTHORIZED", "Current user is required");
        }

        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item does not exist"));

        if (!Boolean.TRUE.equals(item.getFindPlayerPublished())) {
            throw new BadRequestException("SESSION_NOT_PUBLISHED", "Session is not published to Find Player");
        }

        if (item.getCancelledAt() != null || item.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("BOOKING_ITEM_CANCELLED", "Booking item has been cancelled");
        }

        if (item.getStartTime() == null || !item.getStartTime().isAfter(OffsetDateTime.now())) {
            throw new BadRequestException("SESSION_ALREADY_STARTED", "Only future sessions can accept join requests");
        }

        BookingItemRepresentativeEntity representative = bookingItemRepresentativeRepository
                .findByBookingItemId(bookingItemId)
                .orElseThrow(() -> new BadRequestException(
                        "BOOKING_REPRESENTATIVE_NOT_FOUND",
                        "Booking item has no representative"
                ));

        if (representative.getCancelledAt() != null || representative.getRepresentativeUser() == null) {
            throw new BadRequestException("BOOKING_REPRESENTATIVE_CANCELLED", "Representative is no longer active");
        }

        if (representative.getRepresentativeUser().getId().equals(currentUserId)) {
            throw new BadRequestException("HOST_CANNOT_JOIN_OWN_SESSION", "Representative cannot create a public join request");
        }

        UserEntity requester = userRepository.findById(currentUserId)
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "Current user does not exist"));

        boolean alreadyParticipant = bookingParticipantRepository
                .existsByBookingItemIdAndUserIdAndCancelledAtIsNull(bookingItemId, currentUserId);

        if (alreadyParticipant) {
            throw new ConflictException("BOOKING_PARTICIPANT_EXISTS", "User already joined this booking item");
        }

        boolean inviteExists = bookingInviteRepository
                .existsByBookingItemIdAndInvitedUserIdAndStatusInAndCancelledAtIsNull(
                        bookingItemId,
                        currentUserId,
                        List.of(BookingInviteStatus.PENDING, BookingInviteStatus.ACCEPTED)
                );

        if (inviteExists) {
            throw new ConflictException("BOOKING_JOIN_REQUEST_EXISTS", "Join request already exists");
        }

        BookingInviteEntity invite = BookingInviteEntity.builder()
                .bookingOrder(item.getBookingOrder())
                .bookingItem(item)
                .invitedUser(requester)
                .invitedByUser(representative.getRepresentativeUser())
                .source(BookingParticipantSource.PUBLIC_JOIN)
                .message(request != null ? request.getMessage() : null)
                .status(BookingInviteStatus.PENDING)
                .sharePaymentStatus(PaymentStatus.UNPAID)
                .build();

        BookingInviteEntity saved;
        try {
            saved = bookingInviteRepository.save(invite);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("BOOKING_JOIN_REQUEST_EXISTS", "Join request already exists");
        }

        domainEventBus.publish(new BookingInviteRequestedEvent(
                saved.getId(),
                item.getId(),
                requester.getId(),
                representative.getRepresentativeUser().getId(),
                OffsetDateTime.now()
        ));

        return saved.getId();
    }
}

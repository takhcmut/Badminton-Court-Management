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
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingInviteRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingOrderRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreateBookingInvite {

    private final BookingOrderRepository bookingOrderRepository;
    private final BookingInviteRepository bookingInviteRepository;
    private final UserRepository userRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public UUID execute(UUID bookingOrderId, CreateBookingInviteRequest request) {
        BookingOrderEntity order = bookingOrderRepository.findById(bookingOrderId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ORDER_NOT_FOUND", "Booking order does not exist"));

        if (order.getBookedByUser() == null) {
            throw new BadRequestException("GUEST_BOOKING_NOT_ALLOWED", "Guest booking cannot invite participants");
        }

        if (!order.getBookedByUser().getId().equals(request.getInvitedByUserId())) {
            throw new BadRequestException("FORBIDDEN_INVITER", "Only booking host can invite participants");
        }

        if (order.getBookedByUser().getId().equals(request.getInvitedUserId())) {
            throw new BadRequestException("INVALID_INVITED_USER", "Host cannot invite themselves");
        }

        UserEntity invitedUser = userRepository.findById(request.getInvitedUserId())
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "Invited user does not exist"));

        boolean exists = bookingInviteRepository.existsByBookingOrderIdAndInvitedUserIdAndStatusIn(
                bookingOrderId,
                request.getInvitedUserId(),
                List.of(
                        BookingInviteStatus.PENDING,
                        BookingInviteStatus.APPROVED
                )
        );

        if (exists) {
            throw new ConflictException("BOOKING_INVITE_EXISTS", "Invite already exists");
        }

        BookingInviteEntity invite = BookingInviteEntity.builder()
                .bookingOrder(order)
                .invitedUser(invitedUser)
                .invitedByUser(order.getBookedByUser())
                .message(request.getMessage())
                .status(BookingInviteStatus.PENDING)
                .build();

        BookingInviteEntity saved = bookingInviteRepository.save(invite);

        BookingItemEntity firstItem = order.getItems().stream()
                .findFirst()
                .orElseThrow(() -> new BadRequestException("BOOKING_ORDER_EMPTY", "Booking order has no items"));

        domainEventBus.publish(new BookingInviteRequestedEvent(
                saved.getId(),
                order.getId(),
                invitedUser.getId(),
                order.getBookedByUser().getId(),
                firstItem.getCourt().getId(),
                OffsetDateTime.now()
        ));

        return saved.getId();
    }
}
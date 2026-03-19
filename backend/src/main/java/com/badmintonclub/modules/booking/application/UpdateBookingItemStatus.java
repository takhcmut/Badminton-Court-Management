package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.event.DomainEventBus;
import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.booking.UpdateBookingItemStatusRequest;
import com.badmintonclub.modules.auth.domain.model.GlobalRole;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.domain.dto.BookingItemStatusChangedEvent;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UpdateBookingItemStatus {

    private final BookingItemRepository bookingItemRepository;
    private final UserRepository userRepository;
    private final DomainEventBus domainEventBus;

    @Transactional
    public void execute(UUID bookingItemId, UpdateBookingItemStatusRequest request) {
        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item does not exist"));

        UserEntity actor = userRepository.findById(request.getActorUserId())
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "Actor does not exist"));

        boolean isOwner = item.getCourt().getOwnerUserId().equals(actor.getId());
        boolean isAdmin = actor.getGlobalRoles().stream().anyMatch(r -> r == GlobalRole.ADMIN);

        if (!isOwner && !isAdmin) {
            throw new BadRequestException("FORBIDDEN_BOOKING_ACTION", "You cannot update this booking item");
        }

        BookingStatus oldStatus = item.getStatus();
        BookingStatus newStatus = mapAction(oldStatus, request.getAction());

        item.setStatus(newStatus);

        if (newStatus == BookingStatus.CONFIRMED) {
            item.setApprovedBy(actor);
            item.setApprovedAt(OffsetDateTime.now());
        }

        if (newStatus == BookingStatus.REJECTED || newStatus == BookingStatus.CANCELLED) {
            item.setCancelledAt(OffsetDateTime.now());
            item.setCancellationReason(request.getReason());
        }

        bookingItemRepository.save(item);

        domainEventBus.publish(new BookingItemStatusChangedEvent(
                item.getId(),
                item.getBookingOrder().getId(),
                item.getCourt().getId(),
                oldStatus,
                newStatus,
                actor.getId(),
                OffsetDateTime.now()
        ));
    }

    private BookingStatus mapAction(BookingStatus current, String actionRaw) {
        String action = actionRaw == null ? "" : actionRaw.trim().toUpperCase();

        return switch (current) {
            case PENDING -> switch (action) {
                case "APPROVE" -> BookingStatus.CONFIRMED;
                case "REJECT" -> BookingStatus.REJECTED;
                case "CANCEL" -> BookingStatus.CANCELLED;
                default -> throw new BadRequestException("INVALID_BOOKING_ACTION", "Invalid action for PENDING");
            };
            case CONFIRMED -> switch (action) {
                case "START" -> BookingStatus.IN_PLAY;
                case "CANCEL" -> BookingStatus.CANCELLED;
                default -> throw new BadRequestException("INVALID_BOOKING_ACTION", "Invalid action for CONFIRMED");
            };
            case IN_PLAY -> switch (action) {
                case "COMPLETE" -> BookingStatus.COMPLETED;
                default -> throw new BadRequestException("INVALID_BOOKING_ACTION", "Invalid action for IN_PLAY");
            };
            default -> throw new BadRequestException("INVALID_BOOKING_STATUS", "Booking item already closed");
        };
    }
}
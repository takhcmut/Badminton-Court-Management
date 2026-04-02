package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.ForbiddenException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.auth.infrastructure.persistence.entity.UserEntity;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemRepresentativeEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepresentativeRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ToggleBookingItemPublication {

    private final BookingItemRepository bookingItemRepository;
    private final BookingItemRepresentativeRepository bookingItemRepresentativeRepository;
    private final UserRepository userRepository;

    @Transactional
    public Map<String, Object> execute(UUID bookingItemId, UUID currentUserId, boolean published) {
        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item not found"));

        BookingItemRepresentativeEntity representative = bookingItemRepresentativeRepository
                .findByBookingItemId(bookingItemId)
                .orElseThrow(() -> new BadRequestException(
                        "BOOKING_REPRESENTATIVE_NOT_FOUND",
                        "Booking item has no representative"
                ));

        if (representative.getRepresentativeUser() == null
                || !representative.getRepresentativeUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("FORBIDDEN_SESSION_PUBLISH", "Only representative can change publish state");
        }

        if (item.getCancelledAt() != null || item.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("BOOKING_ITEM_CANCELLED", "Cancelled session cannot be published");
        }

        if (item.getStartTime() == null || !item.getStartTime().isAfter(OffsetDateTime.now())) {
            throw new BadRequestException("SESSION_ALREADY_STARTED", "Only future sessions can be published");
        }

        if (published) {
            if (!Boolean.TRUE.equals(item.getPlayerCountLocked())) {
                throw new BadRequestException(
                        "PLAYER_COUNT_NOT_LOCKED",
                        "Player count must be locked before publishing"
                );
            }

            if (item.getTargetPlayerCount() == null || item.getTargetPlayerCount() <= 0) {
                throw new BadRequestException(
                        "TARGET_PLAYER_COUNT_REQUIRED",
                        "Target player count must be configured before publishing"
                );
            }

            UserEntity actor = userRepository.findById(currentUserId)
                    .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "Current user does not exist"));

            item.setFindPlayerPublished(true);
            item.setFindPlayerPublishedAt(OffsetDateTime.now());
            item.setFindPlayerPublishedBy(actor);
        } else {
            item.setFindPlayerPublished(false);
        }

        bookingItemRepository.save(item);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("bookingItemId", item.getId());
        result.put("isPublished", item.getFindPlayerPublished());
        result.put("publishedAt", item.getFindPlayerPublishedAt());
        return result;
    }
}

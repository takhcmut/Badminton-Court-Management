package com.badmintonclub.modules.booking.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.booking.UpdateBookingItemPlayerConfigRequest;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemRepresentativeEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepresentativeRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingParticipantRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UpdateBookingItemPlayerConfig {

    private final BookingItemRepository bookingItemRepository;
    private final BookingItemRepresentativeRepository bookingItemRepresentativeRepository;
    private final BookingParticipantRepository bookingParticipantRepository;

    @Transactional
    public Map<String, Object> execute(
            UUID bookingItemId,
            UUID currentUserId,
            UpdateBookingItemPlayerConfigRequest request
    ) {
        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item not found"));

        BookingItemRepresentativeEntity representative = bookingItemRepresentativeRepository
                .findByBookingItemId(bookingItemId)
                .orElseThrow(() -> new BadRequestException(
                        "BOOKING_REPRESENTATIVE_NOT_FOUND",
                        "Booking item has no representative"
                ));

        if (!representative.getRepresentativeUser().getId().equals(currentUserId)) {
            throw new BadRequestException("FORBIDDEN_PLAYER_CONFIG", "Only representative can update player config");
        }

        if (Boolean.TRUE.equals(item.getPlayerCountLocked())) {
            throw new BadRequestException("PLAYER_COUNT_ALREADY_LOCKED", "Player count is already locked");
        }

        Integer targetPlayerCount = request.getTargetPlayerCount();
        if (targetPlayerCount == null
                || !(targetPlayerCount == 2 || targetPlayerCount == 4 || targetPlayerCount == 6 || targetPlayerCount == 8)) {
            throw new BadRequestException("INVALID_TARGET_PLAYER_COUNT", "Target player count must be one of 2, 4, 6, 8");
        }

        long currentParticipants = bookingParticipantRepository.countByBookingItemIdAndCancelledAtIsNull(bookingItemId);
        if (targetPlayerCount < currentParticipants) {
            throw new BadRequestException(
                    "TARGET_PLAYER_COUNT_LESS_THAN_CURRENT",
                    "Target player count cannot be less than current participants"
            );
        }

        item.setTargetPlayerCount(targetPlayerCount);

        long totalPrice = item.getPrice() == null ? 0L : item.getPrice().longValue();
        long shareAmount = BigDecimal.valueOf(totalPrice)
                .divide(BigDecimal.valueOf(targetPlayerCount), 0, RoundingMode.HALF_UP)
                .longValue();

        item.setShareAmount(BigDecimal.valueOf(shareAmount));

        if (Boolean.TRUE.equals(request.getLockPlayerCount())) {
            item.setPlayerCountLocked(true);
        }

        bookingItemRepository.save(item);

        return Map.of(
                "bookingItemId", item.getId(),
                "targetPlayerCount", item.getTargetPlayerCount(),
                "playerCountLocked", item.getPlayerCountLocked(),
                "shareAmount", item.getShareAmount()
        );
    }
}
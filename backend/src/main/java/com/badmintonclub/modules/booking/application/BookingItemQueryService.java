package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.modules.booking.domain.model.BookingOrderStatus;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingItemQueryService {

    private final BookingItemRepository bookingItemRepository;

    public List<UUID> findUnpaidDepositCandidateItemIds(OffsetDateTime now) {
        return bookingItemRepository.findUnpaidDepositCandidateItemIds(
                now,
                BookingStatus.CONFIRMED,
                List.of(
                        BookingOrderStatus.CONFIRMED,
                        BookingOrderStatus.PARTIAL
                )
        );
    }

    public List<UUID> findLateCheckInItemIds(OffsetDateTime cutoff) {
        return bookingItemRepository.findLateCheckInItemIds(
                cutoff,
                BookingStatus.CONFIRMED,
                List.of(
                        BookingOrderStatus.CONFIRMED,
                        BookingOrderStatus.PARTIAL
                )
        );
    }

    public List<UUID> findExpiredPendingItemIds(OffsetDateTime cutoff) {
        return bookingItemRepository.findExpiredPendingItemIds(
                cutoff,
                BookingStatus.PENDING,
                List.of(
                        BookingOrderStatus.PENDING,
                        BookingOrderStatus.CONFIRMED,
                        BookingOrderStatus.PARTIAL
                )
        );
    }
}

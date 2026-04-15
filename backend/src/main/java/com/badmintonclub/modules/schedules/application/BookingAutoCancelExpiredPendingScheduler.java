package com.badmintonclub.modules.schedules.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.badmintonclub.modules.booking.application.BookingBlockingService;
import com.badmintonclub.modules.booking.application.BookingItemQueryService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingAutoCancelExpiredPendingScheduler {

    private final BookingItemQueryService bookingItemQueryService;
    private final AutoCancelExpiredPendingBookingService autoCancelExpiredPendingBookingService;

    @Scheduled(fixedDelay = 60000)
    public void autoCancelExpiredPendingBookings() {
        OffsetDateTime cutoff = OffsetDateTime.now()
                .minusMinutes(BookingBlockingService.PENDING_PAYMENT_HOLD_MINUTES);

        List<UUID> itemIds = bookingItemQueryService.findExpiredPendingItemIds(cutoff);

        itemIds.forEach(autoCancelExpiredPendingBookingService::cancelItemAsync);
    }
}

package com.badmintonclub.modules.schedules.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.badmintonclub.modules.booking.application.BookingItemQueryService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingAutoCancelScheduler {

    private final BookingItemQueryService bookingItemQueryService;
    private final AutoCancelLateCheckInService autoCancelLateCheckInService;

    @Scheduled(fixedDelay = 60000)
    public void autoCancelLateCheckInBookings() {
        OffsetDateTime cutoff = OffsetDateTime.now().minusMinutes(15);

        List<UUID> itemIds = bookingItemQueryService.findLateCheckInItemIds(cutoff);

        itemIds.forEach(autoCancelLateCheckInService::cancelItemAsync);
    }
}
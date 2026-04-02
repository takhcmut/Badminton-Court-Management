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
public class BookingAutoCancelUnpaidDepositScheduler {

    private final BookingItemQueryService bookingItemQueryService;
    private final AutoCancelUnpaidDepositService autoCancelUnpaidDepositService;

    @Scheduled(fixedDelay = 60000)
    public void autoCancelUnpaidDepositBookings() {
        OffsetDateTime approvalCutoff = OffsetDateTime.now().minusMinutes(15);

        List<UUID> itemIds = bookingItemQueryService.findUnpaidDepositCandidateItemIds(approvalCutoff);

        itemIds.forEach(autoCancelUnpaidDepositService::cancelItemAsync);
    }
}
package com.badmintonclub.modules.schedules.application;

import java.util.UUID;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AutoCancelUnpaidDepositService {

    private final AutoCancelUnpaidDepositProcessor processor;

    @Async("bookingAutoCancelExecutor")
    public void cancelItemAsync(UUID bookingItemId) {
        processor.processItem(bookingItemId);
    }
}
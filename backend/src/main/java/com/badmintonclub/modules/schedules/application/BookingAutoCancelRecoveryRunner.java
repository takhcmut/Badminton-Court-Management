package com.badmintonclub.modules.schedules.application;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingAutoCancelRecoveryRunner implements ApplicationRunner {

    private final BookingAutoCancelRecoveryService bookingAutoCancelRecoveryService;

    @Override
    public void run(ApplicationArguments args) {
        bookingAutoCancelRecoveryService.recoverExpiredBookings();
    }
}

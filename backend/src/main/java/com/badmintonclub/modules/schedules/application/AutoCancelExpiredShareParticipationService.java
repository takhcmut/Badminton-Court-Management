package com.badmintonclub.modules.schedules.application;

import java.util.UUID;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AutoCancelExpiredShareParticipationService {

    private final AutoCancelExpiredShareParticipationProcessor processor;

    @Async("bookingAutoCancelExecutor")
    public void cancelParticipationAsync(UUID participationId) {
        processor.processParticipation(participationId);
    }
}

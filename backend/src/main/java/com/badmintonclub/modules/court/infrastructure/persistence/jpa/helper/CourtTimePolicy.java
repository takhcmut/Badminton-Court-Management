package com.badmintonclub.modules.court.infrastructure.persistence.jpa.helper;

import java.time.LocalTime;

import org.springframework.stereotype.Component;
@Component
public class CourtTimePolicy {
    private static final LocalTime DEFAULT_OPEN  = LocalTime.of(6, 0);
    private static final LocalTime DEFAULT_CLOSE = LocalTime.of(22, 0);

    public LocalTime resolveOpen(LocalTime openTime) {
        return openTime != null ? openTime : DEFAULT_OPEN;
    }

    public LocalTime resolveClose(LocalTime closeTime) {
        return closeTime != null ? closeTime : DEFAULT_CLOSE;
    }

    public void validate(LocalTime open, LocalTime close) {
        if (open == null || close == null) {
            throw new IllegalArgumentException("openTime and closeTime are required");
        }
        if (!open.isBefore(close)) {
            throw new IllegalArgumentException("openTime must be before closeTime");
        }
    }
}
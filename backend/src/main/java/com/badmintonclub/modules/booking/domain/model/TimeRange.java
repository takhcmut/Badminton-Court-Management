package com.badmintonclub.modules.booking.domain.model;

import java.time.OffsetDateTime;

public interface TimeRange {
    OffsetDateTime getStartTime();
    OffsetDateTime getEndTime();
}

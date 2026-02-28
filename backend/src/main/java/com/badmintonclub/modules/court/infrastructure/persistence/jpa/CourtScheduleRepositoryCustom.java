package com.badmintonclub.modules.court.infrastructure.persistence.jpa;
import java.time.LocalTime;
import java.util.UUID;

public interface CourtScheduleRepositoryCustom {
    void upsertAllDays(UUID courtId, LocalTime openTime, LocalTime closeTime);
}

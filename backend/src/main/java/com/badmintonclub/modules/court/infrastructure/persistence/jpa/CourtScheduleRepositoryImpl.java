package com.badmintonclub.modules.court.infrastructure.persistence.jpa;
import java.time.LocalTime;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;

@Repository
public class CourtScheduleRepositoryImpl implements CourtScheduleRepositoryCustom{

    private final EntityManager em;

    public CourtScheduleRepositoryImpl(EntityManager em) {
        this.em = em;
    }

    @Override
    public void upsertAllDays(UUID courtId, LocalTime openTime, LocalTime closeTime) {
        String sql = """
            INSERT INTO app.court_schedules (court_id, day_of_week, open_time, close_time)
            VALUES (:courtId, :dow, :openTime, :closeTime)
            ON CONFLICT (court_id, day_of_week)
            DO UPDATE SET open_time = EXCLUDED.open_time, close_time = EXCLUDED.close_time
            """;

        for (int dow = 0; dow <= 6; dow++) {
            em.createNativeQuery(sql)
                .setParameter("courtId", courtId)
                .setParameter("dow", dow)
                .setParameter("openTime", openTime)
                .setParameter("closeTime", closeTime)
                .executeUpdate();
        }
    }
}

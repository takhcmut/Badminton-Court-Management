package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtSchedule;

@Repository
public interface CourtScheduleRepository extends JpaRepository<CourtSchedule, UUID>, CourtScheduleRepositoryCustom{

    List<CourtSchedule> findByCourtIdOrderByDayOfWeekAsc(UUID courtId);

    Optional<CourtSchedule> findByCourtIdAndDayOfWeek(UUID courtId, Short dayOfWeek);
}

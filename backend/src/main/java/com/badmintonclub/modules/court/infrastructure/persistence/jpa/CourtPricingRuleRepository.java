package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtPricingRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CourtPricingRuleRepository extends JpaRepository<CourtPricingRule, UUID> {
    List<CourtPricingRule> findByCourtIdOrderByDayOfWeekAscStartTimeAsc(UUID courtId);
    List<CourtPricingRule> findByCourtIdAndDayOfWeekOrderByStartTimeAsc(UUID courtId, Short dayOfWeek);
    void deleteByCourtId(UUID courtId);
}
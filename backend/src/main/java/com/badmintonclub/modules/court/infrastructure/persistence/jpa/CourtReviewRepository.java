package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CourtReviewRepository extends JpaRepository<CourtReview, UUID> {
    List<CourtReview> findByCourtId(UUID courtId);
}
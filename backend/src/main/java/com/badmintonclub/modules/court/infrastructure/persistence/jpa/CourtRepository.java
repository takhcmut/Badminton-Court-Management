package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import java.util.UUID;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;

@Repository
public interface CourtRepository extends JpaRepository<Court, UUID> {

    @Query("""
                SELECT c,
                       COALESCE(AVG(r.rating), 0),
                       COUNT(r),
                       MIN(s.openTime),
                       MAX(s.closeTime)
                FROM Court c
                LEFT JOIN CourtReview r ON r.court.id = c.id
                LEFT JOIN CourtSchedule s ON s.court.id = c.id
                WHERE c.ownerUserId = :ownerId
                  AND c.deletedAt IS NULL
                GROUP BY c
            """)
    List<Object[]> findOwnerCourtDetails(@Param("ownerId") UUID ownerId);

    @Query("""
                SELECT c,
                       COALESCE(AVG(r.rating), 0),
                       COUNT(r)
                FROM Court c
                LEFT JOIN CourtReview r ON r.court.id = c.id
                WHERE c.isPublic = true
                  AND c.deletedAt IS NULL
                GROUP BY c
            """)
    List<Object[]> findUserCourtDetails();

}

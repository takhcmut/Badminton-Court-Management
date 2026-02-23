package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import com.badmintonclub.modules.court.domain.model.OwnerCourtDetailDto;
import com.badmintonclub.modules.court.domain.model.PublicCourtDetailDto;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.UUID;

@Repository
public interface CourtRepository extends JpaRepository<Court, UUID> {

    @Query(
        value = """
            SELECT
                c.id                          AS id,
                c.name                        AS name,
                c.address_line                AS addressLine,
                c.ward                        AS ward,
                c.district                    AS district,
                c.city                        AS city,
                c.hourly_rate                 AS hourlyRate,
                c.is_public                   AS isPublic,
                c.status                      AS status,
                c.amenities                   AS amenities,
                CASE jsonb_typeof(c.amenities::jsonb)
                    WHEN 'object' THEN (
                        SELECT COUNT(*) FROM jsonb_each(c.amenities::jsonb)
                    )
                    WHEN 'array' THEN jsonb_array_length(c.amenities::jsonb)
                    ELSE 0
                END AS amenitiesCount,
                COALESCE(AVG(r.rating), 0)    AS avgRating,
                COUNT(r.id)                   AS reviewCount,
                MIN(s.open_time)              AS openTime,
                MAX(s.close_time)             AS closeTime
            FROM app.courts c
            LEFT JOIN app.court_reviews r
                   ON r.court_id = c.id
            LEFT JOIN app.court_schedules s
                   ON s.court_id = c.id
            WHERE c.owner_user_id = :ownerId
              AND c.deleted_at IS NULL
              AND (:keyword IS NULL OR (
                    LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR LOWER(c.address_line) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR LOWER(COALESCE(c.district, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR LOWER(COALESCE(c.city, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
              ))
              AND (:status IS NULL OR c.status = CAST(:status AS app.court_status))
            GROUP BY c.id
            """,
        countQuery = """
            SELECT COUNT(*)
            FROM (
                SELECT c.id
                FROM app.courts c
                WHERE c.owner_user_id = :ownerId
                  AND c.deleted_at IS NULL
                  AND (:keyword IS NULL OR (
                        LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                     OR LOWER(c.address_line) LIKE LOWER(CONCAT('%', :keyword, '%'))
                     OR LOWER(COALESCE(c.district, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                     OR LOWER(COALESCE(c.city, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                  ))
                  AND (:status IS NULL OR c.status = CAST(:status AS app.court_status))
                GROUP BY c.id
            ) x
            """,
        nativeQuery = true
    )
    Page<OwnerCourtDetailDto> findOwnerCourtDetailsPaged(
            @Param("ownerId") UUID ownerId,
            @Param("keyword") String keyword,
            @Param("status") String status,
            Pageable pageable
    );

    @Query(
        value = """
            SELECT
                c.id                          AS id,
                c.name                        AS name,
                c.address_line                AS addressLine,
                c.ward                        AS ward,
                c.district                    AS district,
                c.city                        AS city,
                c.hourly_rate                 AS hourlyRate,
                c.status                      AS status,
                c.amenities                   AS amenities,
                CASE jsonb_typeof(c.amenities::jsonb)
                    WHEN 'object' THEN (
                        SELECT COUNT(*) FROM jsonb_each(c.amenities::jsonb)
                    )
                    WHEN 'array' THEN jsonb_array_length(c.amenities::jsonb)
                    ELSE 0
                END AS amenitiesCount,
                COALESCE(AVG(r.rating), 0)    AS avgRating,
                COUNT(r.id)                   AS reviewCount
            FROM app.courts c
            LEFT JOIN app.court_reviews r
                   ON r.court_id = c.id
            WHERE c.is_public = TRUE
              AND c.deleted_at IS NULL
              AND (:keyword IS NULL OR (
                    LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR LOWER(c.address_line) LIKE LOWER(CONCAT('%', :keyword, '%'))
              ))
              AND (:city IS NULL OR LOWER(c.city) = LOWER(:city))
              AND (:district IS NULL OR LOWER(c.district) = LOWER(:district))
              AND (:status IS NULL OR c.status = CAST(:status AS app.court_status))
              AND (:minRate IS NULL OR c.hourly_rate >= :minRate)
              AND (:maxRate IS NULL OR c.hourly_rate <= :maxRate)
            GROUP BY c.id
            """,
        countQuery = """
            SELECT COUNT(*)
            FROM (
                SELECT c.id
                FROM app.courts c
                WHERE c.is_public = TRUE
                  AND c.deleted_at IS NULL
                  AND (:keyword IS NULL OR (
                        LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                     OR LOWER(c.address_line) LIKE LOWER(CONCAT('%', :keyword, '%'))
                  ))
                  AND (:city IS NULL OR LOWER(c.city) = LOWER(:city))
                  AND (:district IS NULL OR LOWER(c.district) = LOWER(:district))
                  AND (:status IS NULL OR c.status = CAST(:status AS app.court_status))
                  AND (:minRate IS NULL OR c.hourly_rate >= :minRate)
                  AND (:maxRate IS NULL OR c.hourly_rate <= :maxRate)
                GROUP BY c.id
            ) x
            """,
        nativeQuery = true
    )
    Page<PublicCourtDetailDto> findPublicCourtDetailsPaged(
            @Param("keyword") String keyword,
            @Param("city") String city,
            @Param("district") String district,
            @Param("status") String status,
            @Param("minRate") BigDecimal minRate,
            @Param("maxRate") BigDecimal maxRate,
            Pageable pageable
    );
}
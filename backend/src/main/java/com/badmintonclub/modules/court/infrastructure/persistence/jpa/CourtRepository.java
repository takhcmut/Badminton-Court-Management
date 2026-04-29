package com.badmintonclub.modules.court.infrastructure.persistence.jpa;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.badmintonclub.modules.booking.domain.model.CourtCityDistrictWardProjection;
import com.badmintonclub.modules.court.domain.model.OwnerCourtDetailDto;
import com.badmintonclub.modules.court.domain.model.PublicCourtDetailDto;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.staff.infrastructure.persistence.projection.MyManagedCourtProjection;

import jakarta.persistence.LockModeType;

@Repository
public interface CourtRepository extends JpaRepository<Court, UUID>, CourtRepositoryCustom {

    @Query(
        value = """
            SELECT
                c.id                          AS id,
                c.name                        AS name,
                cp.url                        AS coverPhotoUrl,
                c.address_line                AS addressLine,
                c.ward                        AS ward,
                c.district                    AS district,
                c.city                        AS city,

                c.latitude                    AS latitude,
                c.longitude                   AS longitude,

                c.hourly_rate                 AS hourlyRate,
                prs.min_price                 AS minPricePerHour,
                prs.max_price                 AS maxPricePerHour,
                (COALESCE(prs.rule_count, 0) > 0) AS hasPricingRules,

                c.is_public                   AS isPublic,
                c.status                      AS status,
                c.amenities                   AS amenities,
                CASE jsonb_typeof(c.amenities::jsonb)
                    WHEN 'object' THEN (SELECT COUNT(*) FROM jsonb_each(c.amenities::jsonb))
                    WHEN 'array'  THEN jsonb_array_length(c.amenities::jsonb)
                    ELSE 0
                END AS amenitiesCount,

                COALESCE(rv.avg_rating, 0)    AS avgRating,
                COALESCE(rv.review_count, 0)  AS reviewCount,
                COALESCE(bk.active_booking_count, 0) AS activeBookingCount,
                COALESCE(bk.total_revenue, 0) AS totalRevenue,
                COALESCE(ir.report_count, 0) AS reportCount,

                sch.open_time_min             AS openTime,
                sch.close_time_max            AS closeTime,

                sch.schedules_json::text      AS schedulesJson,
                prj.pricing_rules_json::text  AS pricingRulesJson

            FROM app.courts c

            LEFT JOIN LATERAL (
                SELECT p.url
                FROM app.court_photos p
                WHERE p.court_id = c.id
                ORDER BY p.sort_order ASC, p.created_at ASC
                LIMIT 1
            ) cp ON TRUE

            LEFT JOIN LATERAL (
                SELECT
                    COALESCE(AVG(r.rating), 0) AS avg_rating,
                    COUNT(*)                   AS review_count
                FROM app.court_reviews r
                WHERE r.court_id = c.id
                  AND r.status = 'published'
            ) rv ON TRUE

            LEFT JOIN LATERAL (
                SELECT
                    MIN(s.open_time)  AS open_time_min,
                    MAX(s.close_time) AS close_time_max,
                    COALESCE(
                        jsonb_agg(
                            jsonb_build_object(
                                'dayOfWeek', s.day_of_week,
                                'openTime',  to_char(s.open_time, 'HH24:MI'),
                                'closeTime', to_char(s.close_time, 'HH24:MI')
                            )
                            ORDER BY s.day_of_week
                        ),
                        '[]'::jsonb
                    ) AS schedules_json
                FROM app.court_schedules s
                WHERE s.court_id = c.id
            ) sch ON TRUE

            LEFT JOIN LATERAL (
                SELECT
                    COALESCE(
                        jsonb_agg(
                            jsonb_build_object(
                                'dayOfWeek', pr.day_of_week,
                                'startTime', to_char(pr.start_time, 'HH24:MI'),
                                'endTime',   to_char(pr.end_time,   'HH24:MI'),
                                'pricePerHour', pr.price_per_hour
                            )
                            ORDER BY pr.day_of_week, pr.start_time
                        ),
                        '[]'::jsonb
                    ) AS pricing_rules_json
                FROM app.court_pricing_rules pr
                WHERE pr.court_id = c.id
            ) prj ON TRUE

            LEFT JOIN LATERAL (
                SELECT
                    LEAST(
                        c.hourly_rate,
                        COALESCE(MIN(pr.price_per_hour), c.hourly_rate)
                    ) AS min_price,
                    GREATEST(
                        c.hourly_rate,
                        COALESCE(MAX(pr.price_per_hour), c.hourly_rate)
                    ) AS max_price,
                    COUNT(pr.court_id) AS rule_count
                FROM app.court_pricing_rules pr
                WHERE pr.court_id = c.id
            ) prs ON TRUE

            LEFT JOIN LATERAL (
                SELECT
                    COUNT(*) FILTER (
                        WHERE bi.cancelled_at IS NULL
                          AND bi.status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN', 'IN_PLAY')
                    ) AS active_booking_count,
                    COALESCE(SUM(CASE
                        WHEN bi.cancelled_at IS NULL AND bi.status = 'COMPLETED' THEN bi.price
                        ELSE 0
                    END), 0) AS total_revenue
                FROM app.booking_items bi
                WHERE bi.court_id = c.id
            ) bk ON TRUE

            LEFT JOIN LATERAL (
                SELECT COUNT(*) AS report_count
                FROM app.court_issue_reports cir
                WHERE cir.court_id = c.id
            ) ir ON TRUE

            WHERE c.owner_user_id = :ownerId
              AND c.deleted_at IS NULL
              AND (NULLIF(TRIM(:keyword), '') IS NULL OR (
                    LOWER(c.name) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(c.address_line) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(COALESCE(c.ward, '')) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(COALESCE(c.district, '')) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(COALESCE(c.city, '')) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
              ))
              AND (NULLIF(TRIM(:city), '') IS NULL OR LOWER(c.city) = LOWER(TRIM(:city)))
              AND (NULLIF(TRIM(:ward), '') IS NULL OR LOWER(c.ward) = LOWER(TRIM(:ward)))
              AND (NULLIF(TRIM(:district), '') IS NULL OR LOWER(c.district) = LOWER(TRIM(:district)))
              AND (NULLIF(TRIM(:status), '') IS NULL OR c.status = CAST(UPPER(TRIM(:status)) AS app.court_status))

            ORDER BY c.created_at DESC, c.id DESC
            """,
        countQuery = """
            SELECT COUNT(*)
            FROM app.courts c
            WHERE c.owner_user_id = :ownerId
              AND c.deleted_at IS NULL
              AND (NULLIF(TRIM(:keyword), '') IS NULL OR (
                    LOWER(c.name) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(c.address_line) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(COALESCE(c.ward, '')) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(COALESCE(c.district, '')) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(COALESCE(c.city, '')) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
              ))
              AND (NULLIF(TRIM(:city), '') IS NULL OR LOWER(c.city) = LOWER(TRIM(:city)))
              AND (NULLIF(TRIM(:ward), '') IS NULL OR LOWER(c.ward) = LOWER(TRIM(:ward)))
              AND (NULLIF(TRIM(:district), '') IS NULL OR LOWER(c.district) = LOWER(TRIM(:district)))
              AND (NULLIF(TRIM(:status), '') IS NULL OR c.status = CAST(UPPER(TRIM(:status)) AS app.court_status))
            """,
        nativeQuery = true
    )
    Page<OwnerCourtDetailDto> findOwnerCourtDetailsPaged(
        @Param("ownerId") UUID ownerId,
        @Param("keyword") String keyword,
        @Param("city") String city,
        @Param("ward") String ward,
        @Param("district") String district,
        @Param("status") String status,
        Pageable pageable
    );

    @Query(
        value = """
            SELECT
                c.id                          AS id,
                c.name                        AS name,
                cp.url                        AS coverPhotoUrl,
                c.address_line                AS addressLine,
                c.ward                        AS ward,
                c.district                    AS district,
                c.city                        AS city,

                c.latitude                    AS latitude,
                c.longitude                   AS longitude,

                c.hourly_rate                 AS hourlyRate,
                prs.min_price                 AS minPricePerHour,
                prs.max_price                 AS maxPricePerHour,
                (COALESCE(prs.rule_count, 0) > 0) AS hasPricingRules,

                c.status                      AS status,
                c.amenities                   AS amenities,
                CASE jsonb_typeof(c.amenities::jsonb)
                    WHEN 'object' THEN (SELECT COUNT(*) FROM jsonb_each(c.amenities::jsonb))
                    WHEN 'array'  THEN jsonb_array_length(c.amenities::jsonb)
                    ELSE 0
                END AS amenitiesCount,

                COALESCE(rv.avg_rating, 0)    AS avgRating,
                COALESCE(rv.review_count, 0)  AS reviewCount,

                sch.open_time_min             AS openTime,
                sch.close_time_max            AS closeTime,

                sch.schedules_json::text      AS schedulesJson,
                prj.pricing_rules_json::text  AS pricingRulesJson

            FROM app.courts c

            LEFT JOIN LATERAL (
                SELECT p.url
                FROM app.court_photos p
                WHERE p.court_id = c.id
                ORDER BY p.sort_order ASC, p.created_at ASC
                LIMIT 1
            ) cp ON TRUE

            LEFT JOIN LATERAL (
                SELECT
                    COALESCE(AVG(r.rating), 0) AS avg_rating,
                    COUNT(*)                   AS review_count
                FROM app.court_reviews r
                WHERE r.court_id = c.id
                  AND r.status = 'published'
            ) rv ON TRUE

            LEFT JOIN LATERAL (
                SELECT
                    MIN(s.open_time)  AS open_time_min,
                    MAX(s.close_time) AS close_time_max,
                    COALESCE(
                        jsonb_agg(
                            jsonb_build_object(
                                'dayOfWeek', s.day_of_week,
                                'openTime',  to_char(s.open_time, 'HH24:MI'),
                                'closeTime', to_char(s.close_time, 'HH24:MI')
                            )
                            ORDER BY s.day_of_week
                        ),
                        '[]'::jsonb
                    ) AS schedules_json
                FROM app.court_schedules s
                WHERE s.court_id = c.id
            ) sch ON TRUE

            LEFT JOIN LATERAL (
                SELECT
                    COALESCE(
                        jsonb_agg(
                            jsonb_build_object(
                                'dayOfWeek', pr.day_of_week,
                                'startTime', to_char(pr.start_time, 'HH24:MI'),
                                'endTime',   to_char(pr.end_time,   'HH24:MI'),
                                'pricePerHour', pr.price_per_hour
                            )
                            ORDER BY pr.day_of_week, pr.start_time
                        ),
                        '[]'::jsonb
                    ) AS pricing_rules_json
                FROM app.court_pricing_rules pr
                WHERE pr.court_id = c.id
            ) prj ON TRUE

            LEFT JOIN LATERAL (
                SELECT
                    LEAST(
                        c.hourly_rate,
                        COALESCE(MIN(pr.price_per_hour), c.hourly_rate)
                    ) AS min_price,
                    GREATEST(
                        c.hourly_rate,
                        COALESCE(MAX(pr.price_per_hour), c.hourly_rate)
                    ) AS max_price,
                    COUNT(pr.court_id) AS rule_count
                FROM app.court_pricing_rules pr
                WHERE pr.court_id = c.id
            ) prs ON TRUE

            WHERE c.is_public = TRUE
              AND c.deleted_at IS NULL
              AND (
                    c.status <> 'INACTIVE'
                    OR :adminCanViewInactive = TRUE
                    OR (:viewerId IS NOT NULL AND c.owner_user_id = :viewerId)
              )
              AND (NULLIF(TRIM(:keyword), '') IS NULL OR (
                    LOWER(c.name) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(c.address_line) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(COALESCE(c.ward, '')) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(COALESCE(c.city, '')) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
              ))
              AND (NULLIF(TRIM(:city), '') IS NULL OR LOWER(c.city) = LOWER(TRIM(:city)))
              AND (NULLIF(TRIM(:ward), '') IS NULL OR LOWER(c.ward) = LOWER(TRIM(:ward)))
              AND (NULLIF(TRIM(:status), '') IS NULL OR c.status = CAST(UPPER(TRIM(:status)) AS app.court_status))
              AND (:minRate IS NULL OR prs.min_price >= :minRate)
              AND (:maxRate IS NULL OR prs.max_price <= :maxRate)

            ORDER BY c.created_at DESC, c.id DESC
            """,
        countQuery = """
            SELECT COUNT(*)
            FROM app.courts c
            LEFT JOIN LATERAL (
                SELECT
                    LEAST(
                        c.hourly_rate,
                        COALESCE(MIN(pr.price_per_hour), c.hourly_rate)
                    ) AS min_price,
                    GREATEST(
                        c.hourly_rate,
                        COALESCE(MAX(pr.price_per_hour), c.hourly_rate)
                    ) AS max_price
                FROM app.court_pricing_rules pr
                WHERE pr.court_id = c.id
            ) prs ON TRUE
            WHERE c.is_public = TRUE
              AND c.deleted_at IS NULL
              AND (
                    c.status <> 'INACTIVE'
                    OR :adminCanViewInactive = TRUE
                    OR (:viewerId IS NOT NULL AND c.owner_user_id = :viewerId)
              )
              AND (NULLIF(TRIM(:keyword), '') IS NULL OR (
                    LOWER(c.name) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(c.address_line) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(COALESCE(c.ward, '')) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
                    OR LOWER(COALESCE(c.city, '')) LIKE LOWER(CONCAT('%', TRIM(:keyword), '%'))
              ))
              AND (NULLIF(TRIM(:city), '') IS NULL OR LOWER(c.city) = LOWER(TRIM(:city)))
              AND (NULLIF(TRIM(:ward), '') IS NULL OR LOWER(c.ward) = LOWER(TRIM(:ward)))
              AND (NULLIF(TRIM(:status), '') IS NULL OR c.status = CAST(UPPER(TRIM(:status)) AS app.court_status))
              AND (:minRate IS NULL OR prs.min_price >= :minRate)
              AND (:maxRate IS NULL OR prs.max_price <= :maxRate)
            """,
        nativeQuery = true
    )
    Page<PublicCourtDetailDto> findPublicCourtDetailsPaged(
        @Param("viewerId") UUID viewerId,
        @Param("adminCanViewInactive") boolean adminCanViewInactive,
        @Param("keyword") String keyword,
        @Param("city") String city,
        @Param("ward") String ward,
        @Param("status") String status,
        @Param("minRate") BigDecimal minRate,
        @Param("maxRate") BigDecimal maxRate,
        Pageable pageable
    );

    @Query(value = """
        select distinct
            c.city as city,
            c.district as district,
            c.ward as ward
        from app.courts c
        where c.deleted_at is null
          and c.city is not null
          and trim(c.city) <> ''
        order by c.city, c.district, c.ward
        """, nativeQuery = true)
    List<CourtCityDistrictWardProjection> findAllLocationOptions();

    @Query(value = """
        select distinct cast(c.status as varchar)
        from app.courts c
        where c.deleted_at is null
        order by cast(c.status as varchar)
        """, nativeQuery = true)
    List<String> findAllAvailableStatuses();

    @Query(value = """
        select
            c.id as courtId,
            c.name as courtName,
            c.address_line as addressLine,
            c.ward as ward,
            c.district as district,
            c.city as city
        from app.courts c
        where c.owner_user_id = :ownerId
          and c.deleted_at is null
          and c.status = 'ACTIVE'
        order by c.created_at asc
        limit 1
        """, nativeQuery = true)
    Optional<MyManagedCourtProjection> findManagedCourtByOwnerId(@Param("ownerId") UUID ownerId);

    long countByOwnerUserIdAndDeletedAtIsNull(UUID ownerUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Court c where c.id = :courtId")
    Optional<Court> findByIdForUpdate(@Param("courtId") UUID courtId);
}

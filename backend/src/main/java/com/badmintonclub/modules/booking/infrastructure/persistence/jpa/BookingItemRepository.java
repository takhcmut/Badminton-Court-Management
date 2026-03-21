package com.badmintonclub.modules.booking.infrastructure.persistence.jpa;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.projection.BookingItemOwnerProjection;


public interface BookingItemRepository extends JpaRepository<BookingItemEntity, UUID> {

    @Query(value = """
        SELECT
            bi.id AS itemId,
            bi.booking_order_id AS bookingOrderId,
            bi.court_id AS courtId,
            c.name AS courtName,

            au.full_name AS customerName,
            bo.is_guest AS isGuest,
            bo.guest_name AS guestName,
            bo.guest_phone AS guestPhone,

            bi.start_time AS startTime,
            bi.end_time AS endTime,
            bi.price AS price,
            bi.status::text AS status,

            bi.approved_by AS approvedBy,
            bi.approved_at AS approvedAt,
            bi.cancelled_at AS cancelledAt,
            bi.cancellation_reason AS cancellationReason
        FROM app.booking_items bi
        JOIN app.booking_orders bo ON bo.id = bi.booking_order_id
        JOIN app.courts c ON c.id = bi.court_id
        LEFT JOIN app.auth_users au ON au.id = bo.booked_by_user_id
        WHERE bi.court_id = :courtId
            AND (CAST(:status AS app.booking_status) IS NULL OR bi.status = CAST(:status AS app.booking_status))
            AND (CAST(:fromTime AS timestamptz) IS NULL OR bi.start_time >= CAST(:fromTime AS timestamptz))
            AND (CAST(:toTime AS timestamptz) IS NULL OR bi.end_time <= CAST(:toTime AS timestamptz))
        ORDER BY bi.start_time DESC
        """, nativeQuery = true)
    List<BookingItemOwnerProjection> findOwnerItemsByCourtId(
            @Param("courtId") UUID courtId,
            @Param("status") BookingStatus status,
            @Param("fromTime") OffsetDateTime fromTime,
            @Param("toTime") OffsetDateTime toTime
    );
}
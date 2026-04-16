package com.badmintonclub.modules.booking.infrastructure.persistence.jpa;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.booking.domain.model.BookingOrderStatus;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.projection.BookingItemOwnerProjection;
import com.badmintonclub.modules.booking.infrastructure.persistence.projection.OwnerCourtBookingMetricsProjection;

public interface BookingItemRepository extends JpaRepository<BookingItemEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select bi from BookingItemEntity bi where bi.id = :bookingItemId")
    java.util.Optional<BookingItemEntity> findByIdForUpdate(@Param("bookingItemId") UUID bookingItemId);

    @Query("""
        select bi
        from BookingItemEntity bi
        join fetch bi.court c
        join fetch bi.bookingOrder bo
        left join fetch bo.bookedByUser
        where bi.id = :bookingItemId
    """)
    java.util.Optional<BookingItemEntity> findByIdWithNotificationContext(@Param("bookingItemId") UUID bookingItemId);

    @Query("""
        select bi
        from BookingItemEntity bi
        join fetch bi.court c
        where bi.findPlayerPublished = true
          and bi.cancelledAt is null
          and bi.status in :allowedStatuses
          and bi.startTime > :now
        order by bi.startTime asc
    """)
    List<BookingItemEntity> findPublishedFutureItems(
            @Param("now") OffsetDateTime now,
            @Param("allowedStatuses") List<BookingStatus> allowedStatuses
    );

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

    @Query(value = """
        select
            c.id as courtId,
            count(*) filter (
                where bi.cancelled_at is null
                  and bi.status in ('PENDING', 'CONFIRMED', 'CHECKED_IN', 'IN_PLAY')
            ) as activeBookingCount,
            coalesce(sum(case
                when bi.cancelled_at is null and bi.status = 'COMPLETED' then bi.price
                else 0
            end), 0) as totalRevenue
        from app.courts c
        left join app.booking_items bi on bi.court_id = c.id
        where c.owner_user_id = :ownerId
          and c.deleted_at is null
        group by c.id
    """, nativeQuery = true)
    List<OwnerCourtBookingMetricsProjection> findOwnerCourtMetrics(@Param("ownerId") UUID ownerId);

    @Query("""
        select bi.id
        from BookingItemEntity bi
        join bi.bookingOrder bo
        where bi.status = :itemStatus
        and bi.approvedAt is not null
        and bi.cancelledAt is null
        and bo.cancelledAt is null
        and bo.status in :orderStatuses
        and bi.startTime > :now
    """)
    List<UUID> findUnpaidDepositCandidateItemIds(
            @Param("now") OffsetDateTime now,
            @Param("itemStatus") BookingStatus itemStatus,
            @Param("orderStatuses") List<BookingOrderStatus> orderStatuses
    );

    @Query("""
        select bi.id
        from BookingItemEntity bi
        join bi.bookingOrder bo
        where bi.status = :itemStatus
        and bi.startTime <= :cutoff
        and bi.cancelledAt is null
        and bo.cancelledAt is null
        and bo.status in :orderStatuses
    """)
    List<UUID> findLateCheckInItemIds(
            @Param("cutoff") OffsetDateTime cutoff,
            @Param("itemStatus") BookingStatus itemStatus,
            @Param("orderStatuses") List<BookingOrderStatus> orderStatuses
    );

    @Query("""
        select count(bi)
        from BookingItemEntity bi
        where bi.bookingOrder.id = :bookingOrderId
          and bi.status not in :doneStatuses
    """)
    long countActiveItemsByOrderId(
            @Param("bookingOrderId") UUID bookingOrderId,
            @Param("doneStatuses") List<BookingStatus> doneStatuses
    );

    @Query("""
        select count(bi) > 0
        from BookingItemEntity bi
        where bi.bookingOrder.id = :bookingOrderId
          and bi.status = :status
    """)
    boolean existsByBookingOrderIdAndStatus(
            @Param("bookingOrderId") UUID bookingOrderId,
            @Param("status") BookingStatus status
    );

    @Query("""
        select bi.id
        from BookingItemEntity bi
        join bi.bookingOrder bo
        where bi.status = :itemStatus
          and bi.cancelledAt is null
          and bi.createdAt <= :cutoff
          and bo.cancelledAt is null
          and bo.status in :orderStatuses
    """)
    List<UUID> findExpiredPendingItemIds(
            @Param("cutoff") OffsetDateTime cutoff,
            @Param("itemStatus") BookingStatus itemStatus,
            @Param("orderStatuses") List<BookingOrderStatus> orderStatuses
    );
}

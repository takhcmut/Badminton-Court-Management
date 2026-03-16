package com.badmintonclub.modules.booking.infrastructure.persistence.jpa;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;

public interface BookingOrderRepository extends JpaRepository<BookingOrderEntity, UUID>{
    @Query("""
        select bi
        from BookingItemEntity bi
        join fetch bi.bookingOrder bo
        where bi.startTime < :end
        and bi.endTime > :start
        and bi.court.id = :courtId
        and bi.status in :allowedStatus
    """)
    List<BookingItemEntity> getBookingByTimeAndStatusAndCourtId(
        @Param("courtId") UUID courtId,
        @Param("start") OffsetDateTime start,
        @Param("end") OffsetDateTime end,
        @Param("allowedStatus") Collection<BookingStatus> allowedStatus
    );
}

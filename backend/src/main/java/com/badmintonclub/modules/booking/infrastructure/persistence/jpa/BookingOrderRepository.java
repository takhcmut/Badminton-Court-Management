package com.badmintonclub.modules.booking.infrastructure.persistence.jpa;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.projection.MyBookingProjection;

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

    @Query("""
        select
            bi.id as bookingItemId,
            bo.id as bookingOrderId,
            c.id as courtId,
            c.name as venueName,
            c.name as courtName,
            cast(bi.status as string) as status,
            cast(bi.paymentStatus as string) as paymentStatus,
            bi.startTime as startTime,
            bi.endTime as endTime,
            bi.price as totalPrice,
            bi.shareAmount as shareAmount,
            count(distinct bpAll.id) as participantCount,
            bi.targetPlayerCount as targetPlayerCount,
            bi.playerCountLocked as playerCountLocked,
            bi.approvedAt as approvedAt,
            case
                when bir.id is not null then true
                else false
            end as bookedByRepresentative,
            case
                when bir.id is not null and bir.representativeUser.id = :userId then true
                else false
            end as isRepresentative
        from BookingOrderEntity bo
        join bo.items bi
        join bi.court c
        left join BookingParticipantEntity bpAll
            on bpAll.bookingItem.id = bi.id
           and bpAll.cancelledAt is null
        left join BookingItemRepresentativeEntity bir
            on bir.bookingItem.id = bi.id
           and bir.cancelledAt is null
        where
            (
                bo.bookedByUser.id = :userId
                or exists (
                    select 1
                    from BookingParticipantEntity bpMine
                    where bpMine.bookingItem.id = bi.id
                      and bpMine.user.id = :userId
                      and bpMine.cancelledAt is null
                )
                or exists (
                    select 1
                    from BookingInviteEntity inv
                    where inv.bookingItem.id = bi.id
                      and inv.invitedUser.id = :userId
                      and inv.status in :inviteStatuses
                      and inv.cancelledAt is null
                )
            )
        group by
            bi.id, bo.id, c.id, c.name,
            bi.status, bi.paymentStatus,
            bi.startTime, bi.endTime, bi.price, bi.shareAmount,
            bi.targetPlayerCount, bi.playerCountLocked,
            bi.approvedAt,
            bir.id, bir.representativeUser.id
        order by bi.startTime desc
    """)
    List<MyBookingProjection> findMyBookings(
            @Param("userId") UUID userId,
            @Param("inviteStatuses") Collection<BookingInviteStatus> inviteStatuses
    );

    default List<MyBookingProjection> findMyBookings(UUID userId) {
        return findMyBookings(
                userId,
                List.of(BookingInviteStatus.PENDING, BookingInviteStatus.ACCEPTED)
        );
    }
}

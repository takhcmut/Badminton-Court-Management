package com.badmintonclub.modules.booking.infrastructure.persistence.jpa;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.domain.model.BookingParticipantSource;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;
import com.badmintonclub.modules.payment.domain.model.PaymentStatus;

public interface BookingInviteRepository extends JpaRepository<BookingInviteEntity, UUID> {

    boolean existsByBookingItemIdAndInvitedUserIdAndStatusIn(
            UUID bookingItemId,
            UUID invitedUserId,
            Collection<BookingInviteStatus> statuses
    );

    long countByBookingItemIdAndStatusAndCancelledAtIsNull(
            UUID bookingItemId,
            BookingInviteStatus status
    );

    long countByBookingItemIdAndStatusInAndCancelledAtIsNull(
            UUID bookingItemId,
            Collection<BookingInviteStatus> statuses
    );

    List<BookingInviteEntity> findByInvitedUserIdAndStatusIn(
            UUID invitedUserId,
            Collection<BookingInviteStatus> statuses
    );

    List<BookingInviteEntity> findByBookingItemIdAndStatusInAndCancelledAtIsNull(
            UUID bookingItemId,
            Collection<BookingInviteStatus> statuses
    );

    boolean existsByBookingItemIdAndInvitedUserIdAndStatusInAndCancelledAtIsNull(
            UUID bookingItemId,
            UUID invitedUserId,
            Collection<BookingInviteStatus> statuses
    );

    long countByBookingItemIdAndStatusAndSharePaymentStatusAndCancelledAtIsNull(
            UUID bookingItemId,
            BookingInviteStatus status,
            PaymentStatus sharePaymentStatus
    );

    List<BookingInviteEntity> findByBookingItemIdAndCancelledAtIsNullOrderByCreatedAtAsc(UUID bookingItemId);

    Optional<BookingInviteEntity> findFirstByBookingItemIdAndInvitedUserIdAndCancelledAtIsNullOrderByCreatedAtDesc(
            UUID bookingItemId,
            UUID invitedUserId
    );

    Optional<BookingInviteEntity> findFirstByBookingItemIdAndInvitedUserIdAndStatusInAndCancelledAtIsNullOrderByCreatedAtDesc(
            UUID bookingItemId,
            UUID invitedUserId,
            Collection<BookingInviteStatus> statuses
    );

    Optional<BookingInviteEntity> findFirstByBookingItemIdAndInvitedUserIdOrderByCreatedAtDesc(
            UUID bookingItemId,
            UUID invitedUserId
    );

    long countByBookingItemIdAndSourceAndStatusAndCancelledAtIsNull(
            UUID bookingItemId,
            BookingParticipantSource source,
            BookingInviteStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select bi from BookingInviteEntity bi where bi.id = :inviteId")
    Optional<BookingInviteEntity> findByIdForUpdate(@Param("inviteId") UUID inviteId);

    @Query("""
        select bi
        from BookingInviteEntity bi
        join fetch bi.bookingItem item
        join fetch item.court
        join fetch bi.invitedUser
        join fetch bi.invitedByUser
        where bi.id = :inviteId
    """)
    Optional<BookingInviteEntity> findNotificationViewById(@Param("inviteId") UUID inviteId);

    @Query("""
        select bi
        from BookingInviteEntity bi
        where bi.status = :status
          and bi.cancelledAt is null
          and bi.paymentDueAt is not null
          and bi.paymentDueAt <= :cutoff
          and bi.sharePaymentStatus in :paymentStatuses
    """)
    List<BookingInviteEntity> findExpiredConfirmedInvites(
            @Param("status") BookingInviteStatus status,
            @Param("cutoff") java.time.OffsetDateTime cutoff,
            @Param("paymentStatuses") Collection<PaymentStatus> paymentStatuses
    );

}

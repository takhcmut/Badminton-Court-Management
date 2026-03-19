package com.badmintonclub.modules.booking.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.badmintonclub.modules.booking.domain.dto.BookingInviteStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingInviteEntity;

public interface BookingInviteRepository extends JpaRepository<BookingInviteEntity, UUID> {
    boolean existsByBookingOrderIdAndInvitedUserIdAndStatusIn(
            UUID bookingOrderId,
            UUID invitedUserId,
            List<BookingInviteStatus> statuses
    );

    List<BookingInviteEntity> findByBookingOrderId(UUID bookingOrderId);

    Optional<BookingInviteEntity> findByIdAndBookingOrderId(UUID inviteId, UUID bookingOrderId);
}
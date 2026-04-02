package com.badmintonclub.modules.booking.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;

public interface BookingParticipantRepository extends JpaRepository<BookingParticipantEntity, UUID> {

    boolean existsByBookingItemIdAndUserId(UUID bookingItemId, UUID userId);

    boolean existsByBookingItemIdAndUserIdAndCancelledAtIsNull(UUID bookingItemId, UUID userId);

    Optional<BookingParticipantEntity> findFirstByBookingItemIdAndUserIdOrderByCreatedAtDesc(UUID bookingItemId, UUID userId);

    long countByBookingItemId(UUID bookingItemId);

    long countByBookingItemIdAndCancelledAtIsNull(UUID bookingItemId);

    long countByBookingItemIdAndIsHostTrueAndCancelledAtIsNull(UUID bookingItemId);

    List<BookingParticipantEntity> findByBookingItemIdAndCancelledAtIsNull(UUID bookingItemId);

    List<BookingParticipantEntity> findByBookingItemIdAndIsHostTrueAndCancelledAtIsNull(UUID bookingItemId);

    List<BookingParticipantEntity> findByJoinedByInviteIdAndCancelledAtIsNull(UUID joinedByInviteId);
}

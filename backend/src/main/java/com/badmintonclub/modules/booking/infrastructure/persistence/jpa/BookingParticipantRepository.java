package com.badmintonclub.modules.booking.infrastructure.persistence.jpa;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingParticipantEntity;

public interface BookingParticipantRepository extends JpaRepository<BookingParticipantEntity, UUID> {
    boolean existsByBookingOrderIdAndUserId(UUID bookingOrderId, UUID userId);
}

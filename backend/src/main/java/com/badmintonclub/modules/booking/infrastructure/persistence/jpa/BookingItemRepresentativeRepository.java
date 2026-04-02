package com.badmintonclub.modules.booking.infrastructure.persistence.jpa;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemRepresentativeEntity;

public interface BookingItemRepresentativeRepository
        extends JpaRepository<BookingItemRepresentativeEntity, UUID> {

    Optional<BookingItemRepresentativeEntity> findByBookingItemId(UUID bookingItemId);

    boolean existsByBookingItemId(UUID bookingItemId);
}
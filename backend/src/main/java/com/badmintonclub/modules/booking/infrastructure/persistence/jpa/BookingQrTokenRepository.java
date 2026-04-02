package com.badmintonclub.modules.booking.infrastructure.persistence.jpa;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingQrTokenEntity;
import com.badmintonclub.modules.payment.domain.model.QrPurpose;

public interface BookingQrTokenRepository extends JpaRepository<BookingQrTokenEntity, UUID> {
    Optional<BookingQrTokenEntity> findByToken(String token);
    Optional<BookingQrTokenEntity> findFirstByBookingItemIdAndPurposeAndUsedAtIsNullAndExpiredAtAfterOrderByCreatedAtDesc(
            UUID bookingItemId,
            QrPurpose purpose,
            OffsetDateTime now
    );
}

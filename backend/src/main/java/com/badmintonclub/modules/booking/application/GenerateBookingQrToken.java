package com.badmintonclub.modules.booking.application;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingQrTokenEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingQrTokenRepository;
import com.badmintonclub.modules.payment.domain.model.QrPurpose;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GenerateBookingQrToken {

    private final BookingQrTokenRepository bookingQrTokenRepository;

    public BookingQrTokenEntity execute(BookingItemEntity bookingItem, QrPurpose purpose, UUID actorId) {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        BookingQrTokenEntity entity = BookingQrTokenEntity.builder()
                .id(UUID.randomUUID())
                .bookingItem(bookingItem)
                .token(token)
                .purpose(purpose)
                .createdBy(actorId)
                .createdAt(OffsetDateTime.now())
                .expiredAt(OffsetDateTime.now().plusDays(1))
                .build();

        return bookingQrTokenRepository.save(entity);
    }
}
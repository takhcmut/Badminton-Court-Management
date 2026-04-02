package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingQrTokenEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingQrTokenRepository;
import com.badmintonclub.modules.payment.application.PaymentCheckinEligibilityService;
import com.badmintonclub.modules.payment.domain.model.QrPurpose;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ScanBookingQrForCheckin {

    private final BookingQrTokenRepository bookingQrTokenRepository;
    private final BookingItemRepository bookingItemRepository;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;

    @Transactional
    public UUID execute(String token, UUID expectedBookingItemId) {
        BookingQrTokenEntity qr = bookingQrTokenRepository.findByToken(token)
                .orElseThrow(() -> new NotFoundException("QR_NOT_FOUND", "QR token not found"));

        if (qr.getPurpose() != QrPurpose.CHECK_IN) {
            throw new BadRequestException("INVALID_QR_PURPOSE", "QR is not for check-in");
        }

        if (qr.getUsedAt() != null) {
            throw new BadRequestException("QR_ALREADY_USED", "QR already used");
        }

        if (qr.getExpiredAt().isBefore(OffsetDateTime.now())) {
            throw new BadRequestException("QR_EXPIRED", "QR expired");
        }

        var item = qr.getBookingItem();

        if (expectedBookingItemId != null && !expectedBookingItemId.equals(item.getId())) {
            throw new BadRequestException(
                    "QR_BOOKING_MISMATCH",
                    "Scanned QR does not belong to the selected booking"
            );
        }

        if (item.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException(
                    "INVALID_BOOKING_STATUS",
                    "Booking is not in CONFIRMED status"
            );
        }

        if (!paymentCheckinEligibilityService.canCheckIn(item.getId())) {
            throw new BadRequestException(
                    "CHECKIN_PAYMENT_NOT_ELIGIBLE",
                    "Booking is not eligible for check-in because required payments are incomplete"
            );
        }

        item.setStatus(BookingStatus.IN_PLAY);
        bookingItemRepository.save(item);

        qr.setUsedAt(OffsetDateTime.now());
        bookingQrTokenRepository.save(qr);

        return item.getId();
    }
}

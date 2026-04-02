package com.badmintonclub.modules.booking.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.response.booking.BookingCheckinQrResponse;
import com.badmintonclub.modules.booking.domain.model.BookingStatus;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingQrTokenEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingItemRepository;
import com.badmintonclub.modules.booking.infrastructure.persistence.jpa.BookingQrTokenRepository;
import com.badmintonclub.modules.payment.application.PaymentCheckinEligibilityService;
import com.badmintonclub.modules.payment.domain.model.QrPurpose;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GetBookingCheckinQrService {

    private final BookingItemRepository bookingItemRepository;
    private final BookingQrTokenRepository bookingQrTokenRepository;
    private final PaymentCheckinEligibilityService paymentCheckinEligibilityService;

    @Transactional
    public BookingCheckinQrResponse execute(UUID bookingItemId) {
        BookingItemEntity item = bookingItemRepository.findById(bookingItemId)
                .orElseThrow(() -> new NotFoundException("BOOKING_ITEM_NOT_FOUND", "Booking item not found"));

        validate(item);

        OffsetDateTime now = OffsetDateTime.now();

        BookingQrTokenEntity tokenEntity = bookingQrTokenRepository
                .findFirstByBookingItemIdAndPurposeAndUsedAtIsNullAndExpiredAtAfterOrderByCreatedAtDesc(
                        bookingItemId,
                        QrPurpose.CHECK_IN,
                        now
                )
                .orElseGet(() -> createNewToken(item, now));

        return BookingCheckinQrResponse.builder()
                .bookingItemId(item.getId())
                .bookingCode(item.getBookingOrder().getId().toString().substring(0, 8).toUpperCase())
                .token(tokenEntity.getToken())
                .expiredAt(tokenEntity.getExpiredAt())
                .build();
    }

    private void validate(BookingItemEntity item) {
        if (item.getCancelledAt() != null) {
            throw new BadRequestException("BOOKING_CANCELLED", "Booking item has been cancelled");
        }

        if (item.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("INVALID_BOOKING_STATUS", "Booking item is not eligible for check-in QR");
        }

        if (!paymentCheckinEligibilityService.hasPaidDeposit(item.getId())) {
            throw new BadRequestException("DEPOSIT_NOT_PAID", "Deposit must be paid before showing QR");
        }

        if (paymentCheckinEligibilityService.hasUnpaidRequiredInviteShares(item.getId())) {
            throw new BadRequestException(
                    "UNPAID_INVITE_SHARE",
                    "All required invite shares must be paid before showing QR"
            );
        }
    }

    private BookingQrTokenEntity createNewToken(BookingItemEntity item, OffsetDateTime now) {
        BookingQrTokenEntity entity = BookingQrTokenEntity.builder()
                .id(UUID.randomUUID())
                .bookingItem(item)
                .token(UUID.randomUUID().toString())
                .purpose(QrPurpose.CHECK_IN)
                .expiredAt(item.getStartTime().plusMinutes(30))
                .createdAt(now)
                .build();

        return bookingQrTokenRepository.save(entity);
    }
}
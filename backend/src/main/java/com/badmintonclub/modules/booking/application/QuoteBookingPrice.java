package com.badmintonclub.modules.booking.application;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.common.request.booking.CreateBookingRequest;
import com.badmintonclub.common.response.booking.BookingQuoteResponse;
import com.badmintonclub.modules.loyalty.application.MembershipService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class QuoteBookingPrice {

    private static final BigDecimal DEPOSIT_RATE = new BigDecimal("0.5");

    private final MembershipService membershipService;

    @Transactional(readOnly = true)
    public BookingQuoteResponse execute(CreateBookingRequest request) {
        BigDecimal originalTotal = request.getItems().stream()
                .map(item -> item.getPrice() == null ? BigDecimal.ZERO : item.getPrice())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int discountPercent = Boolean.TRUE.equals(request.getIsGuest()) || request.getBookedByUserId() == null
                ? 0
                : membershipService.getCourtBookingDiscountPercent(request.getBookedByUserId());
        BigDecimal discountedTotal = applyDiscount(originalTotal, discountPercent);
        BigDecimal discountAmount = originalTotal.subtract(discountedTotal).max(BigDecimal.ZERO);
        BigDecimal depositAmount = discountedTotal.multiply(DEPOSIT_RATE).setScale(0, RoundingMode.HALF_UP);

        return BookingQuoteResponse.builder()
                .originalTotal(originalTotal)
                .discountPercent(discountPercent)
                .discountAmount(discountAmount)
                .discountedTotal(discountedTotal)
                .depositAmount(depositAmount)
                .build();
    }

    private BigDecimal applyDiscount(BigDecimal price, int discountPercent) {
        BigDecimal safePrice = price == null ? BigDecimal.ZERO : price;
        if (discountPercent <= 0) {
            return safePrice;
        }
        BigDecimal multiplier = BigDecimal.valueOf(100L - discountPercent)
                .divide(BigDecimal.valueOf(100L), 4, RoundingMode.HALF_UP);
        return safePrice.multiply(multiplier).setScale(0, RoundingMode.HALF_UP);
    }
}

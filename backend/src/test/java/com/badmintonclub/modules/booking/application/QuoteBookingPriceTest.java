package com.badmintonclub.modules.booking.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.badmintonclub.common.request.booking.CreateBookingItemRequest;
import com.badmintonclub.common.request.booking.CreateBookingRequest;
import com.badmintonclub.common.response.booking.BookingQuoteResponse;
import com.badmintonclub.modules.loyalty.application.MembershipService;

@ExtendWith(MockitoExtension.class)
class QuoteBookingPriceTest {

    @Mock
    private MembershipService membershipService;

    @InjectMocks
    private QuoteBookingPrice quoteBookingPrice;

    @Test
    @DisplayName("quote applies member discount before calculating 50 percent deposit")
    void execute_AppliesDiscountBeforeDeposit() {
        UUID userId = UUID.randomUUID();
        CreateBookingRequest request = request(userId, BigDecimal.valueOf(140_000));
        when(membershipService.getCourtBookingDiscountPercent(userId)).thenReturn(5);

        BookingQuoteResponse quote = quoteBookingPrice.execute(request);

        assertThat(quote.getOriginalTotal()).isEqualByComparingTo("140000");
        assertThat(quote.getDiscountPercent()).isEqualTo(5);
        assertThat(quote.getDiscountAmount()).isEqualByComparingTo("7000");
        assertThat(quote.getDiscountedTotal()).isEqualByComparingTo("133000");
        assertThat(quote.getDepositAmount()).isEqualByComparingTo("66500");
    }

    @Test
    @DisplayName("quote leaves non-member amount unchanged before deposit")
    void execute_NonMemberDepositUsesFullAmount() {
        UUID userId = UUID.randomUUID();
        CreateBookingRequest request = request(userId, BigDecimal.valueOf(140_000));
        when(membershipService.getCourtBookingDiscountPercent(userId)).thenReturn(0);

        BookingQuoteResponse quote = quoteBookingPrice.execute(request);

        assertThat(quote.getDiscountedTotal()).isEqualByComparingTo("140000");
        assertThat(quote.getDepositAmount()).isEqualByComparingTo("70000");
    }

    private CreateBookingRequest request(UUID userId, BigDecimal price) {
        OffsetDateTime start = OffsetDateTime.now().plusDays(1);
        CreateBookingItemRequest item = new CreateBookingItemRequest();
        item.setStartTime(start);
        item.setEndTime(start.plusHours(1));
        item.setPrice(price);

        CreateBookingRequest request = new CreateBookingRequest();
        request.setCourtId(UUID.randomUUID());
        request.setBookedByUserId(userId);
        request.setIsGuest(false);
        request.setItems(List.of(item));
        return request;
    }
}

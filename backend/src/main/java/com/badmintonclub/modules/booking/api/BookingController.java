package com.badmintonclub.modules.booking.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.request.booking.CreateBookingRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.booking.BookingOrderResponse;
import com.badmintonclub.common.response.booking.BookingQuoteResponse;
import com.badmintonclub.modules.booking.application.CreateBooking;
import com.badmintonclub.modules.booking.application.QuoteBookingPrice;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final CreateBooking createBooking;
    private final QuoteBookingPrice quoteBookingPrice;

    @PostMapping
    public ResponseEntity<ApiResponse<BookingOrderResponse>> createBooking(
            @Valid @RequestBody CreateBookingRequest request
    ) {
        BookingOrderResponse response = createBooking.execute(request);

        ApiResponse<BookingOrderResponse> apiResponse = ApiResponse.<BookingOrderResponse>builder()
                .code("BOOKING_CREATED")
                .status(HttpStatus.CREATED)
                .details(response)
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }

    @PostMapping("/quote")
    public ResponseEntity<ApiResponse<BookingQuoteResponse>> quoteBooking(
            @Valid @RequestBody CreateBookingRequest request
    ) {
        BookingQuoteResponse response = quoteBookingPrice.execute(request);

        ApiResponse<BookingQuoteResponse> apiResponse = ApiResponse.<BookingQuoteResponse>builder()
                .code("BOOKING_QUOTED")
                .status(HttpStatus.OK)
                .details(response)
                .build();

        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/test-email")
    public ResponseEntity<ApiResponse<String>> testEmail() {

        ApiResponse<String> apiResponse = ApiResponse.<String>builder()
                .code("TEST_EMAIL_SENT")
                .status(HttpStatus.OK)
                .details("Test email sent successfully (logged, not actually sent)")
                .build();

        return ResponseEntity.ok(apiResponse);
    }
}

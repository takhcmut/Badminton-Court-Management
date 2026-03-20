package com.badmintonclub.modules.booking.api;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.booking.CreateBookingRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.booking.BookingOrderResponse;
import com.badmintonclub.modules.booking.application.CreateBooking;
import com.badmintonclub.modules.booking.application.EmailService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final CreateBooking createBooking;

    @Autowired
    private EmailService emailService;

    @PostMapping
    public ResponseEntity<ApiResponse<BookingOrderResponse>> createBooking(
            @Valid @RequestBody CreateBookingRequest request
    ) {
        BookingOrderResponse response = createBooking.execute(request);

        String to = "test-email@hcmut.edu.vn"; // Replace with actual email if needed
        String subject = "Test Email from Badminton Club Booking System";
        String text = "This is a email to verify the booking successfully.";
        emailService.sendSimpleMail(to, subject, text);

        ApiResponse<BookingOrderResponse> apiResponse = ApiResponse.<BookingOrderResponse>builder()
                .code("BOOKING_CREATED")
                .status(HttpStatus.CREATED)
                .details(response)
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }

    @GetMapping("/test-email")
    public ResponseEntity<ApiResponse<String>> testEmail() {

        // For testing purposes, we will just log the email instead of sending it
        String to = "test-email@hcmut.edu.vn"; // Replace with actual email if needed
        String subject = "Test Email from Badminton Club Booking System";
        String text = "This is a test email to verify the email sending functionality.";
        emailService.sendSimpleMail(to, subject, text);

        ApiResponse<String> apiResponse = ApiResponse.<String>builder()
                .code("TEST_EMAIL_SENT")
                .status(HttpStatus.OK)
                .details("Test email sent successfully (logged, not actually sent)")
                .build();

        return ResponseEntity.ok(apiResponse);
    }
}
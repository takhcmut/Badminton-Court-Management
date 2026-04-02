package com.badmintonclub.modules.booking.api;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.booking.BookingCheckinQrResponse;
import com.badmintonclub.modules.booking.application.GetBookingCheckinQrService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/booking")
@RequiredArgsConstructor
public class BookingQrController {

    private final GetBookingCheckinQrService getBookingCheckinQrService;

    @PostMapping("/checkin-qr")
    public ResponseEntity<ApiResponse<BookingCheckinQrResponse>> getCheckinQr(
            @RequestBody Map<String, UUID> request
    ) {
        UUID bookingItemId = request.get("bookingItemId");
        BookingCheckinQrResponse response = getBookingCheckinQrService.execute(bookingItemId);
        return ResponseEntity.ok(ApiResponse.of("SUCCESS", HttpStatus.OK, response));
    }
}
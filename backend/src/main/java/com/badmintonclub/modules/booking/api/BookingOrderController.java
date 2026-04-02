package com.badmintonclub.modules.booking.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.booking.MyBookingItemResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.booking.application.GetMyBookings;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/booking-orders")
@RequiredArgsConstructor
public class BookingOrderController {

    private final GetMyBookings getMyBookings;
    private final CurrentUserFacade currentUserFacade;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<MyBookingItemResponse>>> getMyBookings(
            @RequestParam(defaultValue = "ALL") String status
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        List<MyBookingItemResponse> details = getMyBookings.execute(currentUserId, status);

        ApiResponse<List<MyBookingItemResponse>> response = ApiResponse.<List<MyBookingItemResponse>>builder()
                .code("MY_BOOKINGS_FETCHED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }
}
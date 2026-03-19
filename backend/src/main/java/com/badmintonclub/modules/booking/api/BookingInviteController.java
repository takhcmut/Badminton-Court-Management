package com.badmintonclub.modules.booking.api;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.ReviewBookingInviteRequest;
import com.badmintonclub.common.request.booking.CreateBookingInviteRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.modules.booking.application.CancelBookingInvite;
import com.badmintonclub.modules.booking.application.CreateBookingInvite;
import com.badmintonclub.modules.booking.application.ReviewBookingInvite;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/booking-orders")
@RequiredArgsConstructor
public class BookingInviteController {

    private final CreateBookingInvite createBookingInvite;
    private final ReviewBookingInvite reviewBookingInvite;
    private final CancelBookingInvite cancelBookingInvite;

    @PostMapping("/{bookingOrderId}/invites")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createInvite(
            @PathVariable UUID bookingOrderId,
            @RequestBody CreateBookingInviteRequest request
    ) {
        UUID inviteId = createBookingInvite.execute(bookingOrderId, request);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_INVITE_CREATED")
                .status(HttpStatus.CREATED)
                .details(Map.of(
                        "success", true,
                        "bookingOrderId", bookingOrderId,
                        "inviteId", inviteId
                ))
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/invites/{inviteId}/review")
    public ResponseEntity<ApiResponse<Map<String, Object>>> reviewInvite(
            @PathVariable UUID inviteId,
            @RequestBody ReviewBookingInviteRequest request
    ) {
        reviewBookingInvite.execute(inviteId, request);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_INVITE_REVIEWED")
                .status(HttpStatus.OK)
                .details(Map.of(
                        "success", true,
                        "inviteId", inviteId
                ))
                .build();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/invites/{inviteId}/cancel")
    public ResponseEntity<ApiResponse<Map<String, Object>>> cancelInvite(
            @PathVariable UUID inviteId,
            @RequestParam UUID cancelledBy,
            @RequestParam(required = false) String reason
    ) {
        cancelBookingInvite.execute(inviteId, cancelledBy, reason);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_INVITE_CANCELLED")
                .status(HttpStatus.OK)
                .details(Map.of(
                        "success", true,
                        "inviteId", inviteId,
                        "cancelledBy", cancelledBy,
                        "reason", reason
                ))
                .build();

        return ResponseEntity.ok(response);
    }
}
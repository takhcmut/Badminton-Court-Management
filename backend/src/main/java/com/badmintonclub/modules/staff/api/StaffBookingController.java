package com.badmintonclub.modules.staff.api;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.booking.CheckoutSettlementRequest;
import com.badmintonclub.common.request.booking.ScanQrRequest;
import com.badmintonclub.common.response.booking.CheckoutSettlementResponse;
import com.badmintonclub.modules.booking.application.ScanBookingQrForCheckin;
import com.badmintonclub.modules.payment.application.SettleCheckoutPayment;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/staff/bookings")
@RequiredArgsConstructor
@Validated
public class StaffBookingController {

    private final ScanBookingQrForCheckin scanBookingQrForCheckin;
    private final SettleCheckoutPayment settleCheckoutPayment;

    @PostMapping("/checkin/scan")
    public ResponseEntity<?> scanCheckinQr(@Valid @RequestBody ScanQrRequest request) {
        UUID bookingItemId = scanBookingQrForCheckin.execute(request.getToken(), request.getBookingItemId());

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Check-in successful",
                "data", Map.of(
                        "bookingItemId", bookingItemId,
                        "status", "IN_PLAY"
                )
        ));
    }

    @PostMapping("/{bookingItemId}/checkout-settlement")
    public ResponseEntity<?> checkoutSettlement(
            @PathVariable UUID bookingItemId,
            @Valid @RequestBody CheckoutSettlementRequest requestBody,
            @RequestHeader(value = "X-Forwarded-For", required = false) String forwardedFor,
            HttpServletRequest request
    ) {
        String clientIp = extractClientIp(forwardedFor, request);

        CheckoutSettlementResponse result = settleCheckoutPayment.execute(
                bookingItemId,
                requestBody.getFinalAmount(),
                clientIp
        );

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Checkout settlement completed",
                "data", result
        ));
    }

    private String extractClientIp(String forwardedFor, HttpServletRequest request) {
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}

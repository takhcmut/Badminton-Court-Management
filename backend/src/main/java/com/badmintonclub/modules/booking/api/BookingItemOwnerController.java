package com.badmintonclub.modules.booking.api;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.booking.GetCourtBookingItemsRequest;
import com.badmintonclub.common.request.booking.UpdateBookingItemStatusRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.booking.GetCourtBookingItemsResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.booking.application.GetCourtBookingItems;
import com.badmintonclub.modules.booking.application.UpdateBookingItemStatus;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/booking-items")
@RequiredArgsConstructor
@Validated
public class BookingItemOwnerController {

    private final UpdateBookingItemStatus updateBookingItemStatus;
    private final GetCourtBookingItems getCourtBookingItems;
    private final CurrentUserFacade currentUserFacade;

    @GetMapping("/courts/{courtId}")
    public ResponseEntity<ApiResponse<GetCourtBookingItemsResponse>> getByCourt(
            @PathVariable UUID courtId,
            @Valid @ModelAttribute GetCourtBookingItemsRequest request
    ) {
        GetCourtBookingItemsResponse details = getCourtBookingItems.execute(
                courtId,
                currentUserFacade.getCurrentUserId(),
                request.getStatus(),
                request.getFrom(),
                request.getTo()
        );

        ApiResponse<GetCourtBookingItemsResponse> response = ApiResponse.<GetCourtBookingItemsResponse>builder()
                .code("COURT_BOOKING_ITEMS_FETCHED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{bookingItemId}/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateStatus(
            @PathVariable UUID bookingItemId,
            @Valid @RequestBody UpdateBookingItemStatusRequest request
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        updateBookingItemStatus.execute(bookingItemId, currentUserId, request);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_ITEM_STATUS_UPDATED")
                .status(HttpStatus.OK)
                .details(Map.of(
                        "success", true,
                        "bookingItemId", bookingItemId
                ))
                .build();

        return ResponseEntity.ok(response);
    }
}

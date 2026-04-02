package com.badmintonclub.modules.booking.api;

import java.util.Map;
import java.util.UUID;
import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.booking.UpdateBookingItemPlayerConfigRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.booking.application.BookingSessionQueryService;
import com.badmintonclub.modules.booking.application.FindPlayerSessions;
import com.badmintonclub.modules.booking.application.ToggleBookingItemPublication;
import com.badmintonclub.modules.booking.application.UpdateBookingItemPlayerConfig;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/booking-items")
@RequiredArgsConstructor
public class BookingSessionController {

    private final BookingSessionQueryService bookingSessionQueryService;
    private final FindPlayerSessions findPlayerSessions;
    private final UpdateBookingItemPlayerConfig updateBookingItemPlayerConfig;
    private final ToggleBookingItemPublication toggleBookingItemPublication;
    private final CurrentUserFacade currentUserFacade;

    @GetMapping("/find-player")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFindPlayerSessions(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserIdOrNull();
        Map<String, Object> details = findPlayerSessions.execute(currentUserId, q, district, from, to, page, size);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("FIND_PLAYER_SESSIONS_FETCHED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{bookingItemId}/session")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSessionDetails(
            @PathVariable UUID bookingItemId
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        Map<String, Object> details = bookingSessionQueryService.getSessionDetails(bookingItemId, currentUserId);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_SESSION_FETCHED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{bookingItemId}/publish")
    public ResponseEntity<ApiResponse<Map<String, Object>>> publishSession(
            @PathVariable UUID bookingItemId
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        Map<String, Object> details = toggleBookingItemPublication.execute(bookingItemId, currentUserId, true);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_SESSION_PUBLISHED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{bookingItemId}/unpublish")
    public ResponseEntity<ApiResponse<Map<String, Object>>> unpublishSession(
            @PathVariable UUID bookingItemId
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        Map<String, Object> details = toggleBookingItemPublication.execute(bookingItemId, currentUserId, false);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_SESSION_UNPUBLISHED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{bookingItemId}/player-config")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updatePlayerConfig(
            @PathVariable UUID bookingItemId,
            @RequestBody UpdateBookingItemPlayerConfigRequest request
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        Map<String, Object> details = updateBookingItemPlayerConfig.execute(bookingItemId, currentUserId, request);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_PLAYER_CONFIG_UPDATED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
    }
}

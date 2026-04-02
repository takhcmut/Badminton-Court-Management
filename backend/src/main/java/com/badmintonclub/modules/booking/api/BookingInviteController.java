package com.badmintonclub.modules.booking.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.booking.CancelBookingInviteRequest;
import com.badmintonclub.common.request.booking.CreateBookingInviteRequest;
import com.badmintonclub.common.request.booking.CreatePublicJoinRequest;
import com.badmintonclub.common.request.booking.RespondBookingInviteRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.booking.application.CancelBookingInvite;
import com.badmintonclub.modules.booking.application.CreateBookingInvite;
import com.badmintonclub.modules.booking.application.CreatePublicJoinParticipation;
import com.badmintonclub.modules.booking.application.ResolveOwnBookingParticipation;
import com.badmintonclub.modules.booking.application.ReviewBookingParticipation;
import com.badmintonclub.modules.booking.application.RespondBookingInvite;
import com.badmintonclub.modules.booking.domain.dto.RespondBookingInviteResult;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/booking-items")
@RequiredArgsConstructor
public class BookingInviteController {

    private final CreateBookingInvite createBookingInvite;
    private final CreatePublicJoinParticipation createPublicJoinParticipation;
    private final RespondBookingInvite respondBookingInvite;
    private final CancelBookingInvite cancelBookingInvite;
    private final ReviewBookingParticipation reviewBookingParticipation;
    private final ResolveOwnBookingParticipation resolveOwnBookingParticipation;
    private final CurrentUserFacade currentUserFacade;

    @PostMapping("/{bookingItemId}/invites")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createInvite(
            @PathVariable UUID bookingItemId,
            @RequestBody CreateBookingInviteRequest request
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        UUID inviteId = createBookingInvite.execute(bookingItemId, currentUserId, request);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_INVITE_CREATED")
                .status(HttpStatus.CREATED)
                .details(Map.of(
                        "success", true,
                        "bookingItemId", bookingItemId,
                        "inviteId", inviteId
                ))
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{bookingItemId}/join-requests")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createJoinRequest(
            @PathVariable UUID bookingItemId,
            @RequestBody(required = false) CreatePublicJoinRequest request
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        UUID participationId = createPublicJoinParticipation.execute(bookingItemId, currentUserId, request);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_JOIN_REQUEST_CREATED")
                .status(HttpStatus.CREATED)
                .details(Map.of(
                        "success", true,
                        "bookingItemId", bookingItemId,
                        "participationId", participationId
                ))
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/invites/{inviteId}/respond")
    public ResponseEntity<ApiResponse<Map<String, Object>>> respondInvite(
                @PathVariable UUID inviteId,
                @RequestBody RespondBookingInviteRequest request,
                HttpServletRequest servletRequest
        ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();

        RespondBookingInviteResult result = respondBookingInvite.execute(
                inviteId,
                currentUserId,
                request,
                servletRequest.getRemoteAddr()
        );

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("success", true);
        details.put("inviteId", result.inviteId());
        details.put("action", result.action());
        details.put("paymentRequired", result.paymentRequired());
        details.put("paymentUrl", result.paymentUrl());
        details.put("inviteStatus", result.inviteStatus());

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_INVITE_RESPONDED")
                .status(HttpStatus.OK)
                .details(details)
                .build();

        return ResponseEntity.ok(response);
        }

    @PostMapping("/invites/{inviteId}/cancel")
    public ResponseEntity<ApiResponse<Map<String, Object>>> cancelInvite(
            @PathVariable UUID inviteId,
            @RequestBody(required = false) CancelBookingInviteRequest request
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        String reason = request != null ? request.getReason() : null;

        cancelBookingInvite.execute(inviteId, currentUserId, reason);

        ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_INVITE_CANCELLED")
                .status(HttpStatus.OK)
                .details(Map.of(
                        "success", true,
                        "inviteId", inviteId,
                        "cancelledBy", currentUserId,
                        "reason", reason
                ))
                .build();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/participations/{participationId}/confirm")
    public ResponseEntity<ApiResponse<Map<String, Object>>> confirmParticipation(
            @PathVariable UUID participationId
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        Map<String, Object> details = reviewBookingParticipation.confirm(participationId, currentUserId);

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_PARTICIPATION_CONFIRMED")
                .status(HttpStatus.OK)
                .details(details)
                .build());
    }

    @PostMapping("/participations/{participationId}/reject")
    public ResponseEntity<ApiResponse<Map<String, Object>>> rejectParticipation(
            @PathVariable UUID participationId,
            @RequestBody(required = false) CancelBookingInviteRequest request
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        Map<String, Object> details = reviewBookingParticipation.reject(
                participationId,
                currentUserId,
                request != null ? request.getReason() : null
        );

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_PARTICIPATION_REJECTED")
                .status(HttpStatus.OK)
                .details(details)
                .build());
    }

    @PostMapping("/participations/{participationId}/cancel")
    public ResponseEntity<ApiResponse<Map<String, Object>>> cancelParticipation(
            @PathVariable UUID participationId,
            @RequestBody(required = false) CancelBookingInviteRequest request
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        Map<String, Object> details = reviewBookingParticipation.cancel(
                participationId,
                currentUserId,
                request != null ? request.getReason() : null
        );

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_PARTICIPATION_CANCELLED")
                .status(HttpStatus.OK)
                .details(details)
                .build());
    }

    @PostMapping("/participations/{participationId}/self-reject")
    public ResponseEntity<ApiResponse<Map<String, Object>>> selfRejectParticipation(
            @PathVariable UUID participationId,
            @RequestBody(required = false) CancelBookingInviteRequest request
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        Map<String, Object> details = resolveOwnBookingParticipation.selfReject(
                participationId,
                currentUserId,
                request != null ? request.getReason() : null
        );

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_PARTICIPATION_SELF_REJECTED")
                .status(HttpStatus.OK)
                .details(details)
                .build());
    }

    @PostMapping("/participations/{participationId}/self-cancel")
    public ResponseEntity<ApiResponse<Map<String, Object>>> selfCancelParticipation(
            @PathVariable UUID participationId,
            @RequestBody(required = false) CancelBookingInviteRequest request
    ) {
        UUID currentUserId = currentUserFacade.getCurrentUserId();
        Map<String, Object> details = resolveOwnBookingParticipation.selfCancel(
                participationId,
                currentUserId,
                request != null ? request.getReason() : null
        );

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code("BOOKING_PARTICIPATION_SELF_CANCELLED")
                .status(HttpStatus.OK)
                .details(details)
                .build());
    }
}

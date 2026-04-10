package com.badmintonclub.modules.payment.api;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.common.request.payment.CreateDepositPaymentRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.payment.CreateDepositPaymentResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.payment.application.CreateDepositPaymentService;
import com.badmintonclub.modules.payment.application.CreateParticipationSharePayment;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final CreateDepositPaymentService createDepositPaymentService;
    private final CreateParticipationSharePayment createParticipationSharePayment;
    private final CurrentUserFacade currentUserFacade;

    @PostMapping("/deposit/create")
    public ResponseEntity<ApiResponse<CreateDepositPaymentResponse>> createDepositPayment(
            @Valid @RequestBody CreateDepositPaymentRequest request,
            HttpServletRequest httpServletRequest
    ) {
        String clientIp = resolveClientIp(httpServletRequest);
        UUID currentUserId = currentUserFacade.getCurrentUserId();

        CreateDepositPaymentRequest safeRequest = new CreateDepositPaymentRequest(
                request.getBookingItemId(),
                currentUserId
        );

        CreateDepositPaymentResponse response =
                createDepositPaymentService.execute(safeRequest, clientIp);

        return ResponseEntity.ok(ApiResponse.of("SUCCESS", HttpStatus.OK, response));
    }

    @PostMapping("/participations/{participationId}/share/create")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createParticipationSharePayment(
            @PathVariable java.util.UUID participationId,
            HttpServletRequest httpServletRequest
    ) {
        String clientIp = resolveClientIp(httpServletRequest);
        java.util.UUID currentUserId = currentUserFacade.getCurrentUserId();

        java.util.Map<String, Object> details = createParticipationSharePayment.execute(
                participationId,
                currentUserId,
                clientIp
        );

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code("PARTICIPATION_SHARE_PAYMENT_CREATED")
                .status(HttpStatus.OK)
                .details(details)
                .build());
    }

    private String resolveClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}

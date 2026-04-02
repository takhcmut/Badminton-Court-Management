package com.badmintonclub.modules.payment.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.badmintonclub.common.request.payment.CreateDepositPaymentRequest;
import com.badmintonclub.common.response.ApiResponse;
import com.badmintonclub.common.response.payment.CreateDepositPaymentResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.payment.application.CreateParticipationSharePayment;
import com.badmintonclub.modules.payment.application.CreateDepositPaymentService;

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

        CreateDepositPaymentResponse response = createDepositPaymentService.execute(request, clientIp);

        return ResponseEntity.ok(ApiResponse.of("SUCCESS", HttpStatus.OK, response));
    }

    @PostMapping("/participations/{participationId}/share/create")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> createParticipationSharePayment(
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

        return ResponseEntity.ok(ApiResponse.<java.util.Map<String, Object>>builder()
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

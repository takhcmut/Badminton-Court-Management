package com.badmintonclub.modules.payment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.badmintonclub.common.request.payment.CreateDepositPaymentRequest;
import com.badmintonclub.common.response.payment.CreateDepositPaymentResponse;
import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.application.JwtService;
import com.badmintonclub.modules.payment.application.CreateDepositPaymentService;
import com.badmintonclub.modules.payment.application.CreateParticipationSharePayment;
import com.fasterxml.jackson.databind.ObjectMapper;

@WebMvcTest(PaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {
    PaymentController.class,
    JacksonAutoConfiguration.class,
    HttpMessageConvertersAutoConfiguration.class,
    WebMvcAutoConfiguration.class,
    ValidationAutoConfiguration.class
})
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CreateDepositPaymentService createDepositPaymentService;

    @MockBean
    private CreateParticipationSharePayment createParticipationSharePayment;

    @MockBean
    private CurrentUserFacade currentUserFacade;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsService userDetailsService;

    @Test
    void createDepositPayment_UsesForwardedIpAndReturnsResponse() throws Exception {
        UUID bookingItemId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        CreateDepositPaymentRequest request = new CreateDepositPaymentRequest();
        request.setBookingItemId(bookingItemId);
        request.setUserId(userId);

        CreateDepositPaymentResponse response = CreateDepositPaymentResponse.builder()
                .bookingItemId(bookingItemId)
                .depositAmount(new BigDecimal("50000"))
                .paymentUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?mock")
                .txnRef("DP123456")
                .expiredAt(OffsetDateTime.now().plusHours(1))
                .build();

        when(createDepositPaymentService.execute(any(CreateDepositPaymentRequest.class), eq("203.0.113.10")))
                .thenReturn(response);

        mockMvc.perform(post("/api/payments/deposit/create")
                        .header("X-Forwarded-For", "203.0.113.10, 10.0.0.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.details.bookingItemId").value(bookingItemId.toString()))
                .andExpect(jsonPath("$.details.txnRef").value("DP123456"));
    }

    @Test
    void createParticipationSharePayment_ReturnsEnvelopeWithPaymentUrl() throws Exception {
        UUID participationId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();

        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);
        when(createParticipationSharePayment.execute(participationId, currentUserId, "198.51.100.5"))
                .thenReturn(Map.of(
                        "paymentUrl", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?share",
                        "txnRef", "SP123456"
                ));

        mockMvc.perform(post("/api/payments/participations/{participationId}/share/create", participationId)
                        .header("X-Forwarded-For", "198.51.100.5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("PARTICIPATION_SHARE_PAYMENT_CREATED"))
                .andExpect(jsonPath("$.details.paymentUrl")
                        .value("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?share"))
                .andExpect(jsonPath("$.details.txnRef").value("SP123456"));

        verify(createParticipationSharePayment).execute(participationId, currentUserId, "198.51.100.5");
    }

    @Test
    void createParticipationSharePayment_UsesFirstForwardedIpWhenMultiplePresent() throws Exception {
        UUID participationId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();

        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);
        when(createParticipationSharePayment.execute(participationId, currentUserId, "198.51.100.90"))
                .thenReturn(Map.of("paymentUrl", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?share2"));

        mockMvc.perform(post("/api/payments/participations/{participationId}/share/create", participationId)
                        .header("X-Forwarded-For", "198.51.100.90, 10.0.0.2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("PARTICIPATION_SHARE_PAYMENT_CREATED"));

        verify(createParticipationSharePayment).execute(participationId, currentUserId, "198.51.100.90");
    }

    @Test
    void createParticipationSharePayment_UsesRemoteAddrWhenForwardedHeaderMissing() throws Exception {
        UUID participationId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();

        when(currentUserFacade.getCurrentUserId()).thenReturn(currentUserId);
        when(createParticipationSharePayment.execute(participationId, currentUserId, "172.16.0.25"))
                .thenReturn(Map.of("paymentUrl", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?share3"));

        mockMvc.perform(post("/api/payments/participations/{participationId}/share/create", participationId)
                        .with(req -> {
                            req.setRemoteAddr("172.16.0.25");
                            return req;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("PARTICIPATION_SHARE_PAYMENT_CREATED"));

        verify(createParticipationSharePayment).execute(participationId, currentUserId, "172.16.0.25");
    }

    @Test
    void createDepositPayment_UsesRemoteAddrWhenForwardedHeaderMissing() throws Exception {
        UUID bookingItemId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        CreateDepositPaymentRequest request = new CreateDepositPaymentRequest();
        request.setBookingItemId(bookingItemId);
        request.setUserId(userId);

        when(createDepositPaymentService.execute(any(CreateDepositPaymentRequest.class), eq("10.10.10.10")))
                .thenReturn(CreateDepositPaymentResponse.builder()
                        .bookingItemId(bookingItemId)
                        .depositAmount(new BigDecimal("50000"))
                        .paymentUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?remote")
                        .txnRef("DP-REMOTE")
                        .build());

        mockMvc.perform(post("/api/payments/deposit/create")
                        .with(req -> {
                            req.setRemoteAddr("10.10.10.10");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.details.txnRef").value("DP-REMOTE"));

        verify(createDepositPaymentService).execute(any(CreateDepositPaymentRequest.class), eq("10.10.10.10"));
    }
}

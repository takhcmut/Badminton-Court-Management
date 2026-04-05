package com.badmintonclub.modules.payment.api;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.badmintonclub.modules.auth.application.JwtService;
import com.badmintonclub.modules.payment.application.HandleVnpayReturn;

@WebMvcTest(VnPayController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {
    VnPayController.class,
    JacksonAutoConfiguration.class,
    HttpMessageConvertersAutoConfiguration.class,
    WebMvcAutoConfiguration.class,
    ValidationAutoConfiguration.class
})
class VnPayControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HandleVnpayReturn handleVnpayReturn;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsService userDetailsService;

    @Test
    void vnpayReturn_ReturnsSuccessEnvelopeWithTransactionFields() throws Exception {
        when(handleVnpayReturn.execute(anyMap())).thenReturn("Transaction successful");

        mockMvc.perform(get("/api/payments/vnpay/return")
                        .param("vnp_TxnRef", "DP123456")
                        .param("vnp_ResponseCode", "00")
                        .param("vnp_TransactionStatus", "00")
                        .param("vnp_SecureHash", "mock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Transaction successful"))
                .andExpect(jsonPath("$.data.txnRef").value("DP123456"))
                .andExpect(jsonPath("$.data.responseCode").value("00"))
                .andExpect(jsonPath("$.data.transactionStatus").value("00"));

            verify(handleVnpayReturn).execute(argThat(params ->
                "DP123456".equals(params.get("vnp_TxnRef"))
                    && "00".equals(params.get("vnp_ResponseCode"))
                    && "00".equals(params.get("vnp_TransactionStatus"))
                    && "mock".equals(params.get("vnp_SecureHash"))));
            }

            @Test
            void vnpayReturn_PropagatesHandlerMessage() throws Exception {
            when(handleVnpayReturn.execute(anyMap())).thenReturn("Invalid signature");

            mockMvc.perform(get("/api/payments/vnpay/return")
                    .param("vnp_TxnRef", "SP123456")
                    .param("vnp_ResponseCode", "97")
                    .param("vnp_TransactionStatus", "02")
                    .param("vnp_SecureHash", "invalid-hash"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Invalid signature"))
                .andExpect(jsonPath("$.data.txnRef").value("SP123456"))
                .andExpect(jsonPath("$.data.responseCode").value("97"))
                .andExpect(jsonPath("$.data.transactionStatus").value("02"));
    }
}

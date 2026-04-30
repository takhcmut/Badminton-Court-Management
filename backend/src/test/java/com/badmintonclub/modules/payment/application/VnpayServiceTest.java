package com.badmintonclub.modules.payment.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.badmintonclub.common.config.VnpayProperties;
import com.badmintonclub.common.exception.BadRequestException;

class VnpayServiceTest {

    @Test
    void createPaymentUrl_ContainsExpectedQueryParamsAndSanitizedOrderInfo() {
        VnpayService service = new VnpayService(validProperties());

        String url = service.createPaymentUrl(
                "TXN-" + UUID.randomUUID(),
                150_000,
                "Thanh toan dat coc san",
                "203.0.113.10"
        );

        assertThat(url).startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?");

        Map<String, String> query = extractQueryParams(url);
        assertThat(query).containsEntry("vnp_TmnCode", "R4BG0G12");
        assertThat(query).containsEntry("vnp_ReturnUrl", "https://example.ngrok-free.dev/api/payments/vnpay/return");
        assertThat(query).containsEntry("vnp_IpAddr", "203.0.113.10");
        assertThat(query).containsEntry("vnp_Amount", "15000000");
        assertThat(query.get("vnp_SecureHash")).isNotBlank();
        assertThat(query).containsEntry("vnp_OrderInfo", "Thanh toan dat coc san");
    }

    @Test
    void createPaymentUrl_RemovesVietnameseAccentInOrderInfo() {
        VnpayService service = new VnpayService(validProperties());

        String url = service.createPaymentUrl(
                "TXN-" + UUID.randomUUID(),
                100_000,
            "Thanh to\u00E1n \u0111\u1EB7t c\u1ECDc s\u00E2n",
                "198.51.100.25"
        );

        Map<String, String> query = extractQueryParams(url);
        assertThat(query.get("vnp_OrderInfo")).isEqualTo("Thanh toan dat coc san");
    }

    @Test
    void verifySignature_ReturnsTrue_ForFreshlyGeneratedUrl() {
        VnpayService service = new VnpayService(validProperties());

        String url = service.createPaymentUrl(
                "TXN-" + UUID.randomUUID(),
                99_000,
                "san test",
                "192.0.2.1"
        );

        Map<String, String> query = extractQueryParams(url);

        assertThat(service.verifySignature(query)).isTrue();
    }

    @Test
    void verifySignature_ReturnsFalse_WhenPayloadIsTampered() {
        VnpayService service = new VnpayService(validProperties());

        String url = service.createPaymentUrl(
                "TXN-" + UUID.randomUUID(),
                88_000,
                "tamper test",
                "192.0.2.2"
        );

        Map<String, String> query = extractQueryParams(url);
        query.put("vnp_Amount", "12345");

        assertThat(service.verifySignature(query)).isFalse();
    }

    @Test
    void isPaymentUrlStillActive_ReturnsTrue_WhenWithin15Minutes() {
        VnpayService service = new VnpayService(validProperties());

        assertThat(service.isPaymentUrlStillActive(OffsetDateTime.now().minusMinutes(14))).isTrue();
    }

    @Test
    void isPaymentUrlStillActive_ReturnsFalse_WhenExpiredOrNull() {
        VnpayService service = new VnpayService(validProperties());

        assertThat(service.isPaymentUrlStillActive(OffsetDateTime.now().minusMinutes(16))).isFalse();
        assertThat(service.isPaymentUrlStillActive(null)).isFalse();
    }

    @Test
    void createPaymentUrl_ThrowsBadRequest_WhenTmnCodeMissing() {
        VnpayProperties props = validProperties();
        props.setTmnCode(" ");
        VnpayService service = new VnpayService(props);

        assertThatThrownBy(() -> service.createPaymentUrl("TXN1", 1000, "test", "127.0.0.1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("vnpay.tmn-code");
    }

    @Test
    void createPaymentUrl_ThrowsBadRequest_WhenAmountOutsideVnpayRange() {
        VnpayService service = new VnpayService(validProperties());

        assertThatThrownBy(() -> service.createPaymentUrl("TXN0", 0, "free booking", "127.0.0.1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("between 5,000 VND and 1,000,000,000 VND");
        assertThatThrownBy(() -> service.createPaymentUrl("TXN2", 1_000_000_001L, "too much", "127.0.0.1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("between 5,000 VND and 1,000,000,000 VND");
    }

    private VnpayProperties validProperties() {
        VnpayProperties props = new VnpayProperties();
        props.setTmnCode("R4BG0G12");
        props.setHashSecret("NH0ZW0WV5SJXFSBQEP296SKELY5XS5SE");
        props.setPayUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        props.setReturnUrl("https://example.ngrok-free.dev/api/payments/vnpay/return");
        props.setIpnUrl("https://example.ngrok-free.dev/api/payments/vnpay/ipn");
        return props;
    }

    private Map<String, String> extractQueryParams(String url) {
        Map<String, String> params = new HashMap<>();
        String[] parts = url.split("\\?", 2);
        if (parts.length < 2 || parts[1].isBlank()) {
            return params;
        }

        String[] pairs = parts[1].split("&");
        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.US_ASCII);
            String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.US_ASCII) : "";
            params.put(key, value);
        }

        return params;
    }
}

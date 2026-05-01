package com.badmintonclub.modules.payment.application;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.config.VnpayProperties;
import com.badmintonclub.common.exception.BadRequestException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class VnpayService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VNPAY_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final long PAYMENT_URL_EXPIRY_MINUTES = 15L;
    private static final long MIN_AMOUNT_VND = 5_000L;
    private static final long MAX_AMOUNT_VND = 1_000_000_000L;

    private final VnpayProperties props;

    public String createPaymentUrl(String txnRef, long amountVnd, String orderInfo, String ipAddress) {
        validateConfiguration();
        validateAmount(amountVnd);

        Map<String, String> params = new TreeMap<>();
        ZonedDateTime now = ZonedDateTime.now(VN_ZONE);
        String createDate = VNPAY_DATE_FORMAT.format(now);
        String expireDate = VNPAY_DATE_FORMAT.format(now.plusMinutes(15));

        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", props.getTmnCode());
        params.put("vnp_Amount", String.valueOf(amountVnd * 100));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", txnRef);
        params.put("vnp_OrderInfo", removeAccent(orderInfo));
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", props.getReturnUrl());
        params.put("vnp_IpAddr", ipAddress != null ? ipAddress : "127.0.0.1");
        params.put("vnp_CreateDate", createDate);
        params.put("vnp_ExpireDate", expireDate);

        String hashData = buildQuery(params, true);
        String secureHash = hmacSHA512(props.getHashSecret(), hashData);
        params.put("vnp_SecureHash", secureHash);

        return props.getPayUrl() + "?" + buildQuery(params, true);
    }

    public boolean verifySignature(Map<String, String> input) {
        validateConfiguration();

        Map<String, String> params = new TreeMap<>(input);
        String secureHash = params.remove("vnp_SecureHash");
        params.remove("vnp_SecureHashType");

        String signData = buildQuery(params, true);
        String computed = hmacSHA512(props.getHashSecret(), signData);
        return computed.equalsIgnoreCase(secureHash);
    }

    public boolean isPaymentUrlStillActive(OffsetDateTime createdAt) {
        if (createdAt == null) {
            return false;
        }

        return createdAt.plusMinutes(PAYMENT_URL_EXPIRY_MINUTES).isAfter(OffsetDateTime.now());
    }

    private void validateConfiguration() {
        if (isBlank(props.getTmnCode())) {
            throw new BadRequestException(
                    "VNPAY_CONFIG_MISSING",
                    "VNPay configuration is missing: vnpay.tmn-code"
            );
        }

        if (isBlank(props.getHashSecret())) {
            throw new BadRequestException(
                    "VNPAY_CONFIG_MISSING",
                    "VNPay configuration is missing: vnpay.hash-secret"
            );
        }

        if (isBlank(props.getPayUrl())) {
            throw new BadRequestException(
                    "VNPAY_CONFIG_MISSING",
                    "VNPay configuration is missing: vnpay.pay-url"
            );
        }

        if (isBlank(props.getReturnUrl())) {
            throw new BadRequestException(
                    "VNPAY_CONFIG_MISSING",
                    "VNPay configuration is missing: vnpay.return-url"
            );
        }
    }

    private void validateAmount(long amountVnd) {
        if (amountVnd < MIN_AMOUNT_VND || amountVnd > MAX_AMOUNT_VND) {
            throw new BadRequestException(
                    "VNPAY_AMOUNT_OUT_OF_RANGE",
                    "VNPay amount must be between 5,000 VND and 1,000,000,000 VND"
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String buildQuery(Map<String, String> params, boolean encodeValue) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (e.getValue() == null || e.getValue().isBlank()) continue;
            if (sb.length() > 0) sb.append("&");
            sb.append(URLEncoder.encode(e.getKey(), StandardCharsets.US_ASCII));
            sb.append("=");
            sb.append(encodeValue
                    ? URLEncoder.encode(e.getValue(), StandardCharsets.US_ASCII)
                    : e.getValue());
        }
        return sb.toString();
    }

    private String hmacSHA512(String key, String data) {
        try {
            Mac hmac512 = Mac.getInstance("HmacSHA512");
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            hmac512.init(secretKey);
            byte[] bytes = hmac512.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hash = new StringBuilder();
            for (byte b : bytes) hash.append(String.format("%02x", b));
            return hash.toString();
        } catch (Exception e) {
            throw new RuntimeException("Cannot sign VNPAY payload", e);
        }
    }

    private String removeAccent(String s) {
        if (s == null) return "";
        String normalized = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{M}", "").replace("đ", "d").replace("Đ", "D");
    }
}

package com.badmintonclub.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "vnpay")
public class VnpayProperties {
    @NotBlank(message = "vnpay.tmn-code must not be blank")
    private String tmnCode;

    @NotBlank(message = "vnpay.hash-secret must not be blank")
    private String hashSecret;

    @NotBlank(message = "vnpay.pay-url must not be blank")
    private String payUrl;

    @NotBlank(message = "vnpay.return-url must not be blank")
    private String returnUrl;

    @NotBlank(message = "vnpay.ipn-url must not be blank")
    private String ipnUrl;
}

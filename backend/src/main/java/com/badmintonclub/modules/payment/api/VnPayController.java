package com.badmintonclub.modules.payment.api;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.badmintonclub.modules.payment.application.HandleVnpayReturn;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payments/vnpay")
@RequiredArgsConstructor
public class VnPayController {

    private final HandleVnpayReturn handleVnpayReturn;

    @GetMapping("/return")
    public ResponseEntity<?> vnpayReturn(@RequestParam Map<String, String> params) {
        String message = handleVnpayReturn.execute(params);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", message,
                "data", Map.of(
                        "txnRef", params.get("vnp_TxnRef"),
                        "responseCode", params.get("vnp_ResponseCode"),
                        "transactionStatus", params.get("vnp_TransactionStatus")
                )
        ));
    }
}
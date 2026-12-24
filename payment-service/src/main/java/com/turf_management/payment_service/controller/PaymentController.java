package com.turf_management.payment_service.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.turf_management.payment_service.dto.CreatePaymentRequest;
import com.turf_management.payment_service.dto.PaymentCheckoutResponse;
import com.turf_management.payment_service.dto.PaymentVerificationResponse;
import com.turf_management.payment_service.dto.VerifyPaymentRequest;
import com.turf_management.payment_service.service.PaymentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    
    @PostMapping("/verify")
    public ResponseEntity<PaymentVerificationResponse>
            verifyPayment(
                    @AuthenticationPrincipal Jwt jwt,
                    @Valid @RequestBody
                    VerifyPaymentRequest request) {

        Long accountId =
                extractAccountId(jwt);

        return ResponseEntity.ok(
                paymentService.verifyPayment(
                        accountId,
                        request
                )
        );
    }
    
    @PostMapping("/internal/orders")
    public ResponseEntity<PaymentCheckoutResponse>
            createPaymentOrder(
                    @Valid @RequestBody
                    CreatePaymentRequest request) {

        PaymentCheckoutResponse response =
                paymentService.createPaymentOrder(
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    
    
    @PostMapping("/webhooks/razorpay")
    public ResponseEntity<Void> razorpayWebhook(
            @RequestHeader(
                    value = "X-Razorpay-Signature",
                    required = false
            )
            String signature,

            @RequestHeader(
                    value = "X-Razorpay-Event-Id",
                    required = false
            )
            String eventId,

            @RequestBody String rawPayload) {

        paymentService.processRazorpayWebhook(
                rawPayload,
                signature,
                eventId
        );

        return ResponseEntity.ok().build();
    }
    
    
    private Long extractAccountId(
            Jwt jwt) {

        Object accountIdClaim =
                jwt.getClaim("accountId");

        if (accountIdClaim == null) {
            throw new IllegalArgumentException(
                    "Authenticated token does not contain accountId"
            );
        }

        if (accountIdClaim
                instanceof Number number) {

            return number.longValue();
        }

        try {
            return Long.valueOf(
                    accountIdClaim.toString()
            );

        } catch (NumberFormatException exception) {

            throw new IllegalArgumentException(
                    "Authenticated token contains an invalid accountId"
            );
        }
    }
}
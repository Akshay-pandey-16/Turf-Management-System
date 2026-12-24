package com.turf_management.booking_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.turf_management.booking_service.config.InternalFeignConfig;
import com.turf_management.booking_service.dto.payment.CreatePaymentRequest;
import com.turf_management.booking_service.dto.payment.PaymentCheckoutResponse;

@FeignClient(
        name = "PAYMENT-SERVICE",
        configuration = InternalFeignConfig.class
)
public interface PaymentClient {

    @PostMapping("/api/payments/internal/orders")
    PaymentCheckoutResponse createPaymentOrder(
            @RequestBody CreatePaymentRequest request
    );
}
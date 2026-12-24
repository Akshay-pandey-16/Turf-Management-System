package com.turf_management.payment_service.service;

import com.turf_management.payment_service.dto.CreatePaymentRequest;
import com.turf_management.payment_service.dto.PaymentCheckoutResponse;
import com.turf_management.payment_service.dto.PaymentVerificationResponse;
import com.turf_management.payment_service.dto.VerifyPaymentRequest;

public interface PaymentService {

    PaymentCheckoutResponse createPaymentOrder(
            CreatePaymentRequest request);
    
    void processRazorpayWebhook(
            String rawPayload,
            String signature,
            String eventId);
    
    PaymentVerificationResponse verifyPayment(
            Long authenticatedAccountId,
            VerifyPaymentRequest request);
}
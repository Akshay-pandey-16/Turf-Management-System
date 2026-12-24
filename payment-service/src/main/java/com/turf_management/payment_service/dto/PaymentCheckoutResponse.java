package com.turf_management.payment_service.dto;

import java.math.BigDecimal;

import com.turf_management.payment_service.entity.PaymentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCheckoutResponse {

    private String paymentId;

    private String bookingId;

    private String razorpayOrderId;

    private String razorpayKeyId;

    private BigDecimal amount;

    private Long amountSubunits;

    private String currency;

    private PaymentStatus status;

    private String companyName;

    private String customerName;

    private String customerEmail;

    private String customerContact;
}
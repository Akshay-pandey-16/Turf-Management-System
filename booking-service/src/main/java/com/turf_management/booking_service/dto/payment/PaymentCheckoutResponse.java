package com.turf_management.booking_service.dto.payment;

import java.math.BigDecimal;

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

    /*
     * Public Razorpay Test Key ID.
     * Safe to send to Razorpay Checkout.
     * Never include the Razorpay Key Secret.
     */
    private String razorpayKeyId;

    private BigDecimal amount;

    /*
     * Amount in Razorpay currency subunits.
     * Example: INR 1200.00 = 120000 paise.
     */
    private Long amountSubunits;

    private String currency;

    private String status;

    private String companyName;

    private String customerName;

    private String customerEmail;

    private String customerContact;
}
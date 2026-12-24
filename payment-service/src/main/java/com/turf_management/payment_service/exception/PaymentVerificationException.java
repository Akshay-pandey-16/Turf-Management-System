package com.turf_management.payment_service.exception;

public class PaymentVerificationException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PaymentVerificationException(
            String message) {

        super(message);
    }

    public PaymentVerificationException(
            String message,
            Throwable cause) {

        super(message, cause);
    }
}
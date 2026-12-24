package com.turf_management.payment_service.exception;

public class WebhookVerificationException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public WebhookVerificationException(
            String message) {

        super(message);
    }

    public WebhookVerificationException(
            String message,
            Throwable cause) {

        super(message, cause);
    }
}
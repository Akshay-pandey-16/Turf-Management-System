package com.turf_management.booking_service.exception;

public class InvalidTokenClaimsException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidTokenClaimsException(String message) {
        super(message);
    }
}
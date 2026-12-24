package com.turf_management.booking_service.exception;

public class BookingStateException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BookingStateException(String message) {
        super(message);
    }
}
package com.turf_management.booking_service.exception;

public class BookingCreationException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BookingCreationException(String message) {
        super(message);
    }

    public BookingCreationException(
            String message,
            Throwable cause) {

        super(message, cause);
    }
}
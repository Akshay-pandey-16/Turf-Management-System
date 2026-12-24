package com.turf_management.booking_service.exception;

public class SlotNotAvailableException
        extends RuntimeException {

    public SlotNotAvailableException(
            String message) {

        super(message);
    }
}
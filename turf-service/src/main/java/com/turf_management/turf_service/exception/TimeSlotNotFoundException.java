package com.turf_management.turf_service.exception;

public class TimeSlotNotFoundException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public TimeSlotNotFoundException(String message) {
        super(message);
    }
}
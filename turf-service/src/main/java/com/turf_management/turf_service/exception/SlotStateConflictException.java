package com.turf_management.turf_service.exception;

public class SlotStateConflictException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SlotStateConflictException(String message) {
        super(message);
    }
}
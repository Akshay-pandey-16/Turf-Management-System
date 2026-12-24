package com.turf_management.turf_service.exception;

public class InvalidSlotStatusException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidSlotStatusException(String message) {
        super(message);
    }
}
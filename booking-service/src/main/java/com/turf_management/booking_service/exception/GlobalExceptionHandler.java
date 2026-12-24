package com.turf_management.booking_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(
            BookingNotFoundException.class)
    @ResponseStatus(
            HttpStatus.NOT_FOUND)
    public String handleBookingNotFound(
            BookingNotFoundException ex) {

        return ex.getMessage();
    }

    @ExceptionHandler(
            SlotNotAvailableException.class)
    @ResponseStatus(
            HttpStatus.BAD_REQUEST)
    public String handleSlotNotAvailable(
            SlotNotAvailableException ex) {

        return ex.getMessage();
    }
}
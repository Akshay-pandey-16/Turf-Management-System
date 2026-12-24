package com.turf_management.booking_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.turf_management.booking_service.dto.BookingResponse;
import com.turf_management.booking_service.dto.internal.BookingPaymentResultRequest;
import com.turf_management.booking_service.service.BookingService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/bookings/internal")
@RequiredArgsConstructor
public class InternalBookingController {

    private final BookingService bookingService;

    @PutMapping(
        "/{bookingId}/payment-success"
    )
    public ResponseEntity<BookingResponse>
            confirmBookingPayment(
                    @PathVariable String bookingId,
                    @Valid @RequestBody
                    BookingPaymentResultRequest request) {

        return ResponseEntity.ok(
                bookingService.confirmBookingPayment(
                        bookingId,
                        request
                )
        );
    }

    @PutMapping(
        "/{bookingId}/payment-failed"
    )
    public ResponseEntity<BookingResponse>
            failBookingPayment(
                    @PathVariable String bookingId,
                    @Valid @RequestBody
                    BookingPaymentResultRequest request) {

        return ResponseEntity.ok(
                bookingService.failBookingPayment(
                        bookingId,
                        request
                )
        );
    }
}
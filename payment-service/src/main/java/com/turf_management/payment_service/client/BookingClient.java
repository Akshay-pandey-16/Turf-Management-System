package com.turf_management.payment_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.turf_management.payment_service.config.InternalFeignConfig;
import com.turf_management.payment_service.dto.internal.BookingPaymentResultRequest;

@FeignClient(
        name = "BOOKING-SERVICE",
        configuration = InternalFeignConfig.class
)
public interface BookingClient {

    @PutMapping(
            "/api/bookings/internal/{bookingId}/payment-success"
    )
    void confirmBooking(
            @PathVariable("bookingId")
            String bookingId,
            @RequestBody
            BookingPaymentResultRequest request);

    @PutMapping(
            "/api/bookings/internal/{bookingId}/payment-failed"
    )
    void failBooking(
            @PathVariable("bookingId")
            String bookingId,
            @RequestBody
            BookingPaymentResultRequest request);
}
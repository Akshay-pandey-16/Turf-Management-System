package com.turf_management.booking_service.dto;

import com.turf_management.booking_service.dto.payment.PaymentCheckoutResponse;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingInitiationResponse {

    private BookingResponse booking;

    private PaymentCheckoutResponse payment;
}
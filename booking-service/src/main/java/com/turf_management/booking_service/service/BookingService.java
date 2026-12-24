package com.turf_management.booking_service.service;

import java.util.List;

import com.turf_management.booking_service.dto.BookingInitiationResponse;
import com.turf_management.booking_service.dto.BookingResponse;
import com.turf_management.booking_service.dto.CreateBookingRequest;
import com.turf_management.booking_service.dto.internal.BookingPaymentResultRequest;

public interface BookingService {

    BookingInitiationResponse createBooking(
            Long authenticatedAccountId,
            String idempotencyKey,
            CreateBookingRequest request);

    BookingResponse getBookingById(
            String bookingId,
            Long authenticatedAccountId,
            String authenticatedRole);

    List<BookingResponse> getMyBookings(
            Long authenticatedAccountId);

    BookingResponse cancelBooking(
            String bookingId,
            Long authenticatedAccountId,
            String authenticatedRole);
    
    
    BookingResponse confirmBookingPayment(
            String bookingId,
            BookingPaymentResultRequest request);

    BookingResponse failBookingPayment(
            String bookingId,
            BookingPaymentResultRequest request);
}
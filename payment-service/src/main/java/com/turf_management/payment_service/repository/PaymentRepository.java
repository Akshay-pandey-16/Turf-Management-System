package com.turf_management.payment_service.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.turf_management.payment_service.entity.Payment;

public interface PaymentRepository
        extends JpaRepository<Payment, String> {

    Optional<Payment> findByBookingId(
            String bookingId);

    Optional<Payment> findByRazorpayOrderId(
            String razorpayOrderId);

    Optional<Payment> findByRazorpayPaymentId(
            String razorpayPaymentId);
}
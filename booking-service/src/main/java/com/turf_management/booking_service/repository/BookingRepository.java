package com.turf_management.booking_service.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.turf_management.booking_service.entity.Booking;
import com.turf_management.booking_service.entity.BookingStatus;

public interface BookingRepository
        extends JpaRepository<Booking, String> {

    Optional<Booking> findByIdempotencyKey(
            String idempotencyKey);

    List<Booking> findByAccountIdOrderByCreatedAtDesc(
            Long accountId);

    Optional<Booking> findByBookingIdAndAccountId(
            String bookingId,
            Long accountId);

    boolean existsBySlotIdAndStatusIn(
            Long slotId,
            List<BookingStatus> statuses);

    List<Booking>
            findByStatusAndHoldExpiresAtLessThanEqual(
                    BookingStatus status,
                    LocalDateTime currentTime);
    
}
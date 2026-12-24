package com.turf_management.booking_service.scheduler;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.turf_management.booking_service.service.BookingExpiryService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class BookingExpiryScheduler {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    BookingExpiryScheduler.class
            );

    private final BookingExpiryService
            bookingExpiryService;

    @Scheduled(
            fixedDelayString =
                    "${booking.expiry.scheduler-delay-ms:30000}"
    )
    public void expirePendingBookings() {

        LOGGER.debug(
                "Booking expiry scheduler started at {}",
                LocalDateTime.now()
        );

        int expiredCount =
                bookingExpiryService
                        .expirePendingBookings();

        if (expiredCount > 0) {

            LOGGER.info(
                    "Booking expiry scheduler expired {} booking(s)",
                    expiredCount
            );
        }
    }
}
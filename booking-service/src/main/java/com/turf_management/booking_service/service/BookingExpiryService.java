package com.turf_management.booking_service.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.turf_management.booking_service.client.TurfClient;
import com.turf_management.booking_service.dto.internal.SlotReleaseRequest;
import com.turf_management.booking_service.entity.Booking;
import com.turf_management.booking_service.entity.BookingStatus;
import com.turf_management.booking_service.repository.BookingRepository;

import feign.FeignException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingExpiryService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    BookingExpiryService.class
            );

    private final BookingRepository bookingRepository;
    private final TurfClient turfClient;
    private final TransactionTemplate transactionTemplate;

    public int expirePendingBookings() {

        LocalDateTime now =
                LocalDateTime.now();

        List<Booking> expiredBookings =
                bookingRepository
                        .findByStatusAndHoldExpiresAtLessThanEqual(
                                BookingStatus.PENDING_PAYMENT,
                                now
                        );

        int expiredCount = 0;

        for (Booking booking : expiredBookings) {

            if (expireOneBooking(
                    booking.getBookingId(),
                    now)) {

                expiredCount++;
            }
        }

        return expiredCount;
    }

    private boolean expireOneBooking(
            String bookingId,
            LocalDateTime now) {

        Booking booking =
                bookingRepository
                        .findById(bookingId)
                        .orElse(null);

        if (booking == null
                || booking.getStatus()
                        != BookingStatus.PENDING_PAYMENT) {

            return false;
        }

        /*
         * Recheck after the original query because payment
         * confirmation may be running concurrently.
         */
        if (booking.getHoldExpiresAt() == null
                || booking.getHoldExpiresAt()
                        .isAfter(now)) {

            return false;
        }

        try {
            turfClient.releaseSlot(
                    booking.getSlotId(),
                    SlotReleaseRequest.builder()
                            .bookingId(
                                    UUID.fromString(
                                            booking.getBookingId()
                                    )
                            )
                            .build()
            );

        } catch (FeignException.Conflict exception) {

            /*
             * The slot may already have been released by
             * another expiry attempt.
             *
             * Continue marking this pending booking EXPIRED.
             */
            LOGGER.warn(
                    "Slot {} was already released or was not held by booking {}",
                    booking.getSlotId(),
                    bookingId
            );

        } catch (FeignException exception) {

            /*
             * Do not mark the booking EXPIRED when Turf Service
             * is temporarily unavailable. Retry on the next run.
             */
            LOGGER.error(
                    "Could not release slot {} for expired booking {}. "
                            + "HTTP status: {}",
                    booking.getSlotId(),
                    bookingId,
                    exception.status()
            );

            return false;
        }

        Boolean updated =
                transactionTemplate.execute(status -> {

                    Booking current =
                            bookingRepository
                                    .findById(bookingId)
                                    .orElse(null);

                    if (current == null
                            || current.getStatus()
                                    != BookingStatus
                                            .PENDING_PAYMENT) {

                        return false;
                    }

                    if (current.getHoldExpiresAt() == null
                            || current.getHoldExpiresAt()
                                    .isAfter(
                                            LocalDateTime.now()
                                    )) {

                        return false;
                    }

                    current.setStatus(
                            BookingStatus.EXPIRED
                    );

                    current.setUpdatedAt(
                            LocalDateTime.now()
                    );

                    bookingRepository.saveAndFlush(
                            current
                    );

                    return true;
                });

        return Boolean.TRUE.equals(updated);
    }
}
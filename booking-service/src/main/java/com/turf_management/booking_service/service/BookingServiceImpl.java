package com.turf_management.booking_service.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.turf_management.booking_service.client.CustomerClient;
import com.turf_management.booking_service.client.PaymentClient;
import com.turf_management.booking_service.client.TurfClient;
import com.turf_management.booking_service.config.BookingProperties;
import com.turf_management.booking_service.dto.BookingInitiationResponse;
import com.turf_management.booking_service.dto.BookingResponse;
import com.turf_management.booking_service.dto.CreateBookingRequest;
import com.turf_management.booking_service.dto.internal.BookingPaymentResultRequest;
import com.turf_management.booking_service.dto.internal.CustomerLookupResponse;
import com.turf_management.booking_service.dto.internal.SlotConfirmationRequest;
import com.turf_management.booking_service.dto.internal.SlotHoldRequest;
import com.turf_management.booking_service.dto.internal.SlotReleaseRequest;
import com.turf_management.booking_service.dto.internal.TurfSlotResponse;
import com.turf_management.booking_service.dto.payment.CreatePaymentRequest;
import com.turf_management.booking_service.dto.payment.PaymentCheckoutResponse;
import com.turf_management.booking_service.entity.Booking;
import com.turf_management.booking_service.entity.BookingStatus;
import com.turf_management.booking_service.exception.BookingNotFoundException;
import com.turf_management.booking_service.exception.BookingStateException;
import com.turf_management.booking_service.exception.BookingCreationException;
import com.turf_management.booking_service.repository.BookingRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final String ADMIN_ROLE = "ADMIN";
    private static final String AVAILABLE_STATUS = "AVAILABLE";

    private final BookingRepository bookingRepository;
    private final CustomerClient customerClient;
    private final TurfClient turfClient;
    private final BookingProperties bookingProperties;
    private final TransactionTemplate transactionTemplate;
    private final PaymentClient paymentClient;
    
    @Override
    public BookingInitiationResponse createBooking(
            Long authenticatedAccountId,
            String idempotencyKey,
            CreateBookingRequest request) {

        Booking existingBooking =
                bookingRepository.findByIdempotencyKey(
                        idempotencyKey
                ).orElse(null);

        if (existingBooking != null) {

            verifyBookingOwnership(
                    existingBooking,
                    authenticatedAccountId,
                    null
            );

            CustomerLookupResponse customer =
                    customerClient.getCustomerByAccountId(
                            authenticatedAccountId
                    );

            return createCheckoutResponse(
                    existingBooking,
                    customer
            );
        }

        CustomerLookupResponse customer =
                customerClient.getCustomerByAccountId(
                        authenticatedAccountId
                );

        TurfSlotResponse slot =
                turfClient.getSlotDetails(
                        request.getSlotId()
                );

        if (!"AVAILABLE".equals(slot.getStatus())) {
            throw new BookingStateException(
                    "Selected slot is not available"
            );
        }

        String bookingId =
                UUID.randomUUID().toString();

        LocalDateTime now =
                LocalDateTime.now();

        LocalDateTime holdExpiresAt =
                now.plusSeconds(
                        bookingProperties.getDurationSeconds()
                );

        turfClient.holdSlot(
                request.getSlotId(),
                SlotHoldRequest.builder()
                        .bookingId(
                                UUID.fromString(bookingId)
                        )
                        .holdExpiresAt(holdExpiresAt)
                        .build()
        );

        try {
            Booking savedBooking =
                    transactionTemplate.execute(status -> {

                        Booking booking =
                                Booking.builder()
                                        .bookingId(bookingId)
                                        .accountId(
                                                authenticatedAccountId
                                        )
                                        .customerId(
                                                customer.getCustomerId()
                                        )
                                        .turfId(
                                                slot.getTurfId()
                                        )
                                        .slotId(
                                                slot.getSlotId()
                                        )
                                        .price(
                                                slot.getPrice()
                                        )
                                        .status(
                                                BookingStatus.PENDING_PAYMENT
                                        )
                                        .createdAt(now)
                                        .updatedAt(now)
                                        .holdExpiresAt(
                                                holdExpiresAt
                                        )
                                        .idempotencyKey(
                                                idempotencyKey
                                        )
                                        .build();

                        return bookingRepository
                                .saveAndFlush(booking);
                    });

            if (savedBooking == null) {
                throw new BookingCreationException(
                        "Booking could not be created"
                );
            }

            /*
             * The booking transaction has committed by this point.
             * Payment Service is called only after the commit.
             */
            return createCheckoutResponse(
                    savedBooking,
                    customer
            );

        } catch (Exception exception) {

            releaseSlotSafely(
                    request.getSlotId(),
                    bookingId
            );

            if (exception
                    instanceof DataIntegrityViolationException) {

                Booking duplicateBooking =
                        bookingRepository
                                .findByIdempotencyKey(
                                        idempotencyKey
                                )
                                .orElse(null);

                if (duplicateBooking != null) {
                    return createCheckoutResponse(
                            duplicateBooking,
                            customer
                    );
                }
            }

            if (exception
                    instanceof BookingCreationException
                    bookingCreationException) {

                throw bookingCreationException;
            }

            throw new BookingCreationException(
                    "Booking could not be created",
                    exception
            );
        }
    }

    @Override
    public BookingResponse getBookingById(
            String bookingId,
            Long authenticatedAccountId,
            String authenticatedRole) {

        Booking booking =
                findBookingById(bookingId);

        verifyBookingOwnership(
                booking,
                authenticatedAccountId,
                authenticatedRole
        );

        return toResponse(booking);
    }

    @Override
    public List<BookingResponse> getMyBookings(
            Long authenticatedAccountId) {

        return bookingRepository
                .findByAccountIdOrderByCreatedAtDesc(
                        authenticatedAccountId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public BookingResponse cancelBooking(
            String bookingId,
            Long authenticatedAccountId,
            String authenticatedRole) {

        Booking booking =
                findBookingById(bookingId);

        verifyBookingOwnership(
                booking,
                authenticatedAccountId,
                authenticatedRole
        );

        if (booking.getStatus()
                != BookingStatus.PENDING_PAYMENT) {

            throw new BookingStateException(
                    "Only a pending-payment booking can be cancelled"
            );
        }

        /*
         * Conditional release succeeds only when the slot is
         * still HELD by this booking.
         */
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

        LocalDateTime now =
                LocalDateTime.now();

        Booking updatedBooking =
                transactionTemplate.execute(status -> {

                    Booking currentBooking =
                            bookingRepository
                                    .findById(
                                            bookingId
                                    )
                                    .orElseThrow(() ->
                                            new BookingNotFoundException(
                                                    "Booking not found with ID: "
                                                    + bookingId
                                            )
                                    );

                    if (currentBooking.getStatus()
                            != BookingStatus
                                    .PENDING_PAYMENT) {

                        throw new BookingStateException(
                                "Booking is no longer eligible for cancellation"
                        );
                    }

                    currentBooking.setStatus(
                            BookingStatus.CANCELLED
                    );

                    currentBooking.setCancelledAt(now);
                    currentBooking.setUpdatedAt(now);

                    return bookingRepository.saveAndFlush(
                            currentBooking
                    );
                });

        if (updatedBooking == null) {
            throw new BookingCreationException(
                    "Booking cancellation could not be completed"
            );
        }

        return toResponse(updatedBooking);
    }

    private Booking findBookingById(
            String bookingId) {

        return bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new BookingNotFoundException(
                                "Booking not found with ID: "
                                + bookingId
                        )
                );
    }

    private void verifyBookingOwnership(
            Booking booking,
            Long authenticatedAccountId,
            String authenticatedRole) {

        boolean isAdmin =
                ADMIN_ROLE.equals(authenticatedRole);

        boolean ownsBooking =
                booking.getAccountId()
                        .equals(authenticatedAccountId);

        if (!isAdmin && !ownsBooking) {
            throw new AccessDeniedException(
                    "You can access only your own bookings"
            );
        }
    }

    private void releaseSlotSafely(
            Long slotId,
            String bookingId) {

        try {
            turfClient.releaseSlot(
                    slotId,
                    SlotReleaseRequest.builder()
                            .bookingId(
                                    UUID.fromString(
                                            bookingId
                                    )
                            )
                            .build()
            );
        } catch (Exception ignored) {
            /*
             * Do not hide the original booking creation failure.
             *
             * Turf Service's expired-hold scheduler will release
             * the orphan hold if this compensation call fails.
             *
             * Logging will be added through AOP/SLF4J.
             */
        }
    }

    private BookingInitiationResponse createCheckoutResponse(
            Booking booking,
            CustomerLookupResponse customer) {

        if (booking.getStatus()
                != BookingStatus.PENDING_PAYMENT) {

            throw new BookingStateException(
                    "Payment can be initiated only for a pending-payment booking"
            );
        }

        PaymentCheckoutResponse payment =
                paymentClient.createPaymentOrder(
                        CreatePaymentRequest.builder()
                                .bookingId(
                                        booking.getBookingId()
                                )
                                .accountId(
                                        booking.getAccountId()
                                )
                                .amount(
                                        booking.getPrice()
                                )
                                .customerName(
                                        customer.getFullName()
                                )
                                .customerEmail(
                                        customer.getEmail()
                                )
                                .customerContact(
                                        customer.getContactNumber()
                                )
                                .build()
                );

        return BookingInitiationResponse.builder()
                .booking(
                        toResponse(booking)
                )
                .payment(payment)
                .build();
    }
    
    
    
    @Override
    public BookingResponse failBookingPayment(
            String bookingId,
            BookingPaymentResultRequest request) {

        Booking booking =
                findBookingById(bookingId);

        if (booking.getStatus()
                == BookingStatus.PAYMENT_FAILED) {

            return toResponse(booking);
        }

        if (booking.getStatus()
                != BookingStatus.PENDING_PAYMENT) {

            throw new BookingStateException(
                    "Booking cannot be failed from status: "
                            + booking.getStatus()
            );
        }

        /*
         * Conditionally changes:
         * Turf slot HELD -> AVAILABLE
         *
         * The booking ID must match heldByBookingId.
         */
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

        LocalDateTime now =
                LocalDateTime.now();

        Booking updatedBooking =
                transactionTemplate.execute(status -> {

                    Booking current =
                            findBookingById(bookingId);

                    if (current.getStatus()
                            == BookingStatus.PAYMENT_FAILED) {

                        return current;
                    }

                    if (current.getStatus()
                            != BookingStatus.PENDING_PAYMENT) {

                        throw new BookingStateException(
                                "Booking is no longer eligible for payment failure"
                        );
                    }

                    current.setStatus(
                            BookingStatus.PAYMENT_FAILED
                    );

                    current.setUpdatedAt(now);
                    current.setPaymentReference(
                            request.getPaymentId()
                    );

                    return bookingRepository
                            .saveAndFlush(current);
                });

        return toResponse(updatedBooking);
    }
   
    
    
@Override
public BookingResponse confirmBookingPayment(
        String bookingId,
        BookingPaymentResultRequest request) {

    Booking booking =
            findBookingById(bookingId);

    if (booking.getStatus()
            == BookingStatus.CONFIRMED) {

        return toResponse(booking);
    }

    if (booking.getStatus()
            != BookingStatus.PENDING_PAYMENT) {

        throw new BookingStateException(
                "Booking cannot be confirmed from status: "
                        + booking.getStatus()
        );
    }

    /*
     * This succeeds only when the Turf slot remains
     * HELD by this booking ID.
     */
    
    if (booking.getHoldExpiresAt() == null
            || !booking.getHoldExpiresAt()
                    .isAfter(LocalDateTime.now())) {

        throw new BookingStateException(
                "Booking hold has expired"
        );
    }
    turfClient.confirmSlot(
            booking.getSlotId(),
            SlotConfirmationRequest.builder()
                    .bookingId(
                            UUID.fromString(
                                    booking.getBookingId()
                            )
                    )
                    .build()
    );

    LocalDateTime now =
            LocalDateTime.now();

    Booking updatedBooking =
            transactionTemplate.execute(status -> {

                Booking currentBooking =
                        findBookingById(bookingId);

                if (currentBooking.getStatus()
                        == BookingStatus.CONFIRMED) {

                    return currentBooking;
                }

                if (currentBooking.getStatus()
                        != BookingStatus.PENDING_PAYMENT) {

                    throw new BookingStateException(
                            "Booking is no longer eligible for confirmation"
                    );
                }

                currentBooking.setStatus(
                        BookingStatus.CONFIRMED
                );

                currentBooking.setConfirmedAt(now);
                currentBooking.setUpdatedAt(now);

                currentBooking.setPaymentReference(
                        request.getPaymentId()
                );

                return bookingRepository.saveAndFlush(
                        currentBooking
                );
            });

    if (updatedBooking == null) {
        throw new BookingCreationException(
                "Booking confirmation could not be completed"
        );
    }

    return toResponse(updatedBooking);
}
 


    private BookingResponse toResponse(
            Booking booking) {

        return BookingResponse.builder()
                .bookingId(booking.getBookingId())
                .customerId(booking.getCustomerId())
                .turfId(booking.getTurfId())
                .slotId(booking.getSlotId())
                .price(booking.getPrice())
                .status(booking.getStatus())
                .createdAt(booking.getCreatedAt())
                .holdExpiresAt(
                        booking.getHoldExpiresAt()
                )
                .confirmedAt(
                        booking.getConfirmedAt()
                )
                .cancelledAt(
                        booking.getCancelledAt()
                )
                .build();
    }
}
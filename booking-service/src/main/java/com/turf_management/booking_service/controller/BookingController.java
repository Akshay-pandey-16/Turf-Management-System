package com.turf_management.booking_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.turf_management.booking_service.dto.BookingInitiationResponse;
import com.turf_management.booking_service.dto.BookingResponse;
import com.turf_management.booking_service.dto.CreateBookingRequest;
import com.turf_management.booking_service.exception.InvalidTokenClaimsException;
import com.turf_management.booking_service.service.BookingService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private static final String IDEMPOTENCY_KEY_HEADER =
            "Idempotency-Key";

    private final BookingService bookingService;

    /**
     * Initiates the booking/payment workflow.
     *
     * This endpoint:
     * 1. Obtains the authenticated account ID from the JWT.
     * 2. Resolves the Customer profile.
     * 3. Retrieves authoritative slot details and price.
     * 4. Acquires the Turf slot as HELD.
     * 5. Creates a PENDING_PAYMENT booking.
     *
     * Payment Service integration will be invoked after this
     * booking phase is verified.
     */
    @PreAuthorize(
            "hasAnyRole('CUSTOMER', 'OWNER', 'ADMIN')"
    )
    @PostMapping
    public ResponseEntity<BookingInitiationResponse> createBooking(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(IDEMPOTENCY_KEY_HEADER)
            String idempotencyKey,
            @Valid @RequestBody
            CreateBookingRequest request) {

        if (idempotencyKey == null
                || idempotencyKey.isBlank()) {

            throw new IllegalArgumentException(
                    "Idempotency-Key header is required"
            );
        }

        if (idempotencyKey.length() > 100) {
            throw new IllegalArgumentException(
                    "Idempotency-Key cannot exceed 100 characters"
            );
        }

        Long accountId = extractAccountId(jwt);

        BookingInitiationResponse response =
                bookingService.createBooking(
                        accountId,
                        idempotencyKey.trim(),
                        request
                );
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    /**
     * Returns one booking.
     *
     * The booking owner may access it.
     * An ADMIN may access any booking.
     */
    @PreAuthorize(
            "hasAnyRole('CUSTOMER', 'OWNER', 'ADMIN')"
    )
    @GetMapping("/{bookingId}")
    public ResponseEntity<BookingResponse> getBookingById(
            @PathVariable String bookingId,
            @AuthenticationPrincipal Jwt jwt) {

        Long accountId = extractAccountId(jwt);
        String role = extractRole(jwt);

        BookingResponse response =
                bookingService.getBookingById(
                        bookingId,
                        accountId,
                        role
                );

        return ResponseEntity.ok(response);
    }

    /**
     * Returns all bookings belonging to the authenticated
     * account.
     */
    @PreAuthorize(
            "hasAnyRole('CUSTOMER', 'OWNER', 'ADMIN')"
    )
    @GetMapping("/me")
    public ResponseEntity<List<BookingResponse>>
            getMyBookings(
                    @AuthenticationPrincipal Jwt jwt) {

        Long accountId = extractAccountId(jwt);

        List<BookingResponse> responses =
                bookingService.getMyBookings(
                        accountId
                );

        return ResponseEntity.ok(responses);
    }

    /**
     * Cancels a booking only while it is still
     * PENDING_PAYMENT.
     *
     * This endpoint releases the Turf slot only when the
     * slot remains held by this booking ID.
     */
    @PreAuthorize(
            "hasAnyRole('CUSTOMER', 'OWNER', 'ADMIN')"
    )
    @PatchMapping("/{bookingId}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable String bookingId,
            @AuthenticationPrincipal Jwt jwt) {

        Long accountId = extractAccountId(jwt);
        String role = extractRole(jwt);

        BookingResponse response =
                bookingService.cancelBooking(
                        bookingId,
                        accountId,
                        role
                );

        return ResponseEntity.ok(response);
    }

    private Long extractAccountId(Jwt jwt) {

        Object accountIdClaim =
                jwt.getClaim("accountId");

        if (accountIdClaim == null) {
            throw new InvalidTokenClaimsException(
                    "Authenticated token does not contain an account ID"
            );
        }

        if (accountIdClaim instanceof Number number) {
            return number.longValue();
        }

        try {
            return Long.valueOf(
                    accountIdClaim.toString()
            );

        } catch (NumberFormatException exception) {

            throw new InvalidTokenClaimsException(
                    "Authenticated token contains an invalid account ID"
            );
        }
    }

    private String extractRole(Jwt jwt) {

        String role =
                jwt.getClaimAsString("role");

        if (role == null || role.isBlank()) {
            throw new InvalidTokenClaimsException(
                    "Authenticated token does not contain a valid role"
            );
        }

        return role;
    }
}
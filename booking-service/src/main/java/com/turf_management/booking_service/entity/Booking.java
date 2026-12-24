package com.turf_management.booking_service.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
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
@Entity
@Table(
        name = "bookings",
        indexes = {
                @Index(
                        name = "idx_booking_account_id",
                        columnList = "account_id"
                ),
                @Index(
                        name = "idx_booking_customer_id",
                        columnList = "customer_id"
                ),
                @Index(
                        name = "idx_booking_slot_id",
                        columnList = "slot_id"
                ),
                @Index(
                        name = "idx_booking_status_expiry",
                        columnList = "status, hold_expires_at"
                )
        }
)
public class Booking {

    @Id
    @Column(
            name = "booking_id",
            nullable = false,
            updatable = false,
            length = 36
    )
    private String bookingId;

    @Column(
            name = "account_id",
            nullable = false,
            updatable = false
    )
    private Long accountId;

    @Column(
            name = "customer_id",
            nullable = false,
            updatable = false
    )
    private Long customerId;

    @Column(
            name = "turf_id",
            nullable = false,
            updatable = false
    )
    private Long turfId;

    @Column(
            name = "slot_id",
            nullable = false,
            updatable = false
    )
    private Long slotId;

    @Column(
            name = "price",
            nullable = false,
            precision = 10,
            scale = 2,
            updatable = false
    )
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 30
    )
    private BookingStatus status;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private LocalDateTime updatedAt;

    @Column(
            name = "hold_expires_at",
            nullable = false
    )
    private LocalDateTime holdExpiresAt;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(
            name = "payment_reference",
            length = 100
    )
    private String paymentReference;

    @Column(
            name = "idempotency_key",
            nullable = false,
            unique = true,
            updatable = false,
            length = 100
    )
    private String idempotencyKey;
}
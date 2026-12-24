package com.turf_management.payment_service.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_booking",
                        columnNames = "booking_id"
                ),
                @UniqueConstraint(
                        name = "uk_razorpay_order",
                        columnNames = "razorpay_order_id"
                )
        },
        indexes = {
                @Index(
                        name = "idx_payment_account",
                        columnList = "account_id"
                ),
                @Index(
                        name = "idx_payment_status",
                        columnList = "status"
                )
        }
)
public class Payment {

    @Id
    @Column(
            name = "payment_id",
            nullable = false,
            updatable = false,
            length = 36
    )
    private String paymentId;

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
            name = "amount",
            nullable = false,
            precision = 10,
            scale = 2,
            updatable = false
    )
    private BigDecimal amount;

    @Column(
            name = "amount_subunits",
            nullable = false,
            updatable = false
    )
    private Long amountSubunits;

    @Column(
            name = "currency",
            nullable = false,
            updatable = false,
            length = 10
    )
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 30
    )
    private PaymentStatus status;

    @Column(
            name = "razorpay_order_id",
            nullable = false,
            length = 100
    )
    private String razorpayOrderId;

    @Column(
            name = "razorpay_payment_id",
            unique = true,
            length = 100
    )
    private String razorpayPaymentId;

    @Column(
            name = "payment_method",
            length = 50
    )
    private String paymentMethod;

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

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(
            name = "failure_reason",
            length = 500
    )
    private String failureReason;
}
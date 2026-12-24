package com.turf_management.booking_service.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.turf_management.booking_service.entity.BookingStatus;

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
public class BookingResponse {

    private String bookingId;

    private Long customerId;

    private Long turfId;

    private Long slotId;

    private BigDecimal price;

    private BookingStatus status;

    private LocalDateTime createdAt;

    private LocalDateTime holdExpiresAt;

    private LocalDateTime confirmedAt;

    private LocalDateTime cancelledAt;
}
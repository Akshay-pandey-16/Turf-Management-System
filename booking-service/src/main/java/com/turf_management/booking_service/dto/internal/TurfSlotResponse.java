package com.turf_management.booking_service.dto.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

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
public class TurfSlotResponse {

    private Long slotId;

    private Long turfId;

    private BigDecimal price;

    private LocalDate date;

    private LocalTime startTime;

    private LocalTime endTime;

    private String status;

    private String heldByBookingId;

    private LocalDateTime holdExpiresAt;
}
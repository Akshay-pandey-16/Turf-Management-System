package com.turf_management.turf_service.dto.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import com.turf_management.turf_service.entity.SlotStatus;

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
public class InternalSlotResponse {

    private Long slotId;

    private Long turfId;

    private BigDecimal price;

    private LocalDate date;

    private LocalTime startTime;

    private LocalTime endTime;

    private SlotStatus status;

    private String heldByBookingId;

    private LocalDateTime holdExpiresAt;
}
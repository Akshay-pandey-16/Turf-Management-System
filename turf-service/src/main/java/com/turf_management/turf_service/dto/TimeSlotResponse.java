package com.turf_management.turf_service.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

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
public class TimeSlotResponse {

    private Long slotId;

    private Long turfId;

    private LocalDate date;

    private LocalTime startTime;

    private LocalTime endTime;
    
    private BigDecimal price;

    private SlotStatus status;
}
package com.turf_management.turf_service.dto;

import com.turf_management.turf_service.entity.SlotStatus;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSlotStatusRequest {

    @NotNull(message = "Slot status is required")
    private SlotStatus status;
}
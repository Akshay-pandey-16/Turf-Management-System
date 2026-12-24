package com.turf_management.turf_service.dto.internal;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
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
public class SlotConfirmationRequest {

    @NotNull(message = "Booking ID is required")
    private UUID bookingId;
}
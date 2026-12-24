package com.turf_management.booking_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.turf_management.booking_service.config.InternalFeignConfig;
import com.turf_management.booking_service.dto.internal.SlotConfirmationRequest;
import com.turf_management.booking_service.dto.internal.SlotHoldRequest;
import com.turf_management.booking_service.dto.internal.SlotReleaseRequest;
import com.turf_management.booking_service.dto.internal.TurfSlotResponse;

@FeignClient(
        name = "TURF-SERVICE",
        configuration = InternalFeignConfig.class
)
public interface TurfClient {

    @GetMapping("/api/turfs/internal/slots/{slotId}")
    TurfSlotResponse getSlotDetails(
            @PathVariable Long slotId);

    @PostMapping(
            "/api/turfs/internal/slots/{slotId}/hold"
    )
    TurfSlotResponse holdSlot(
            @PathVariable Long slotId,
            @RequestBody SlotHoldRequest request);

    @PutMapping(
            "/api/turfs/internal/slots/{slotId}/confirm"
    )
    TurfSlotResponse confirmSlot(
            @PathVariable Long slotId,
            @RequestBody SlotConfirmationRequest request);

    @PutMapping(
            "/api/turfs/internal/slots/{slotId}/release"
    )
    TurfSlotResponse releaseSlot(
            @PathVariable Long slotId,
            @RequestBody SlotReleaseRequest request);
}
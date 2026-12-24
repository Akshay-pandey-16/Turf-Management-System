package com.turf_management.turf_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.turf_management.turf_service.dto.internal.InternalSlotResponse;
import com.turf_management.turf_service.dto.internal.SlotConfirmationRequest;
import com.turf_management.turf_service.dto.internal.SlotHoldRequest;
import com.turf_management.turf_service.dto.internal.SlotReleaseRequest;
import com.turf_management.turf_service.service.TurfService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/turfs/internal/slots")
@RequiredArgsConstructor
public class InternalSlotController {

    private final TurfService turfService;

    /**
     * Returns authoritative slot details and price
     * to Booking Service.
     */
    @GetMapping("/{slotId}")
    public ResponseEntity<InternalSlotResponse>
            getSlotDetails(
                    @PathVariable Long slotId) {

        InternalSlotResponse response =
                turfService.getInternalSlotDetails(
                        slotId
                );

        return ResponseEntity.ok(response);
    }

    /**
     * Atomically changes:
     * AVAILABLE -> HELD
     */
    @PostMapping("/{slotId}/hold")
    public ResponseEntity<InternalSlotResponse>
            holdSlot(
                    @PathVariable Long slotId,
                    @Valid @RequestBody
                    SlotHoldRequest request) {

        InternalSlotResponse response =
                turfService.holdSlot(
                        slotId,
                        request
                );

        return ResponseEntity.ok(response);
    }

    /**
     * Conditionally changes:
     * HELD -> BOOKED
     *
     * Only succeeds when the supplied booking ID
     * owns the slot hold.
     */
    @PutMapping("/{slotId}/confirm")
    public ResponseEntity<InternalSlotResponse>
            confirmSlot(
                    @PathVariable Long slotId,
                    @Valid @RequestBody
                    SlotConfirmationRequest request) {

        InternalSlotResponse response =
                turfService.confirmSlot(
                        slotId,
                        request
                );

        return ResponseEntity.ok(response);
    }

    /**
     * Conditionally changes:
     * HELD -> AVAILABLE
     *
     * Only succeeds when the supplied booking ID
     * owns the slot hold.
     */
    @PutMapping("/{slotId}/release")
    public ResponseEntity<InternalSlotResponse>
            releaseSlot(
                    @PathVariable Long slotId,
                    @Valid @RequestBody
                    SlotReleaseRequest request) {

        InternalSlotResponse response =
                turfService.releaseSlot(
                        slotId,
                        request
                );

        return ResponseEntity.ok(response);
    }
}
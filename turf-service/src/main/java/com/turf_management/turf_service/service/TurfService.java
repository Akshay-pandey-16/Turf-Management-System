package com.turf_management.turf_service.service;

import java.time.LocalDate;
import java.util.List;

import com.turf_management.turf_service.dto.TimeSlotRequest;
import com.turf_management.turf_service.dto.TimeSlotResponse;
import com.turf_management.turf_service.dto.TurfRequest;
import com.turf_management.turf_service.dto.TurfResponse;
import com.turf_management.turf_service.dto.UpdateSlotStatusRequest;
import com.turf_management.turf_service.dto.internal.InternalSlotResponse;
import com.turf_management.turf_service.dto.internal.SlotConfirmationRequest;
import com.turf_management.turf_service.dto.internal.SlotHoldRequest;
import com.turf_management.turf_service.dto.internal.SlotReleaseRequest;

public interface TurfService {

    TurfResponse addTurf(
            Long ownerId,
            TurfRequest request);

    TurfResponse getTurfById(Long turfId);

    List<TurfResponse> getAllTurfs();

    TurfResponse updateTurf(
            Long turfId,
            Long authenticatedAccountId,
            String authenticatedRole,
            TurfRequest request);

    void deleteTurf(
            Long turfId,
            Long authenticatedAccountId,
            String authenticatedRole);

    TimeSlotResponse addSlot(
            Long turfId,
            Long authenticatedAccountId,
            String authenticatedRole,
            TimeSlotRequest request);

    List<TimeSlotResponse> getAvailableSlots(
            Long turfId,
            LocalDate date);
    
    TimeSlotResponse updateSlotStatus(
            Long turfId,
            Long slotId,
            Long authenticatedAccountId,
            String authenticatedRole,
            UpdateSlotStatusRequest request);

    void deleteSlot(
            Long turfId,
            Long slotId,
            Long authenticatedAccountId,
            String authenticatedRole);
    
    InternalSlotResponse getInternalSlotDetails(
            Long slotId);

    InternalSlotResponse holdSlot(
            Long slotId,
            SlotHoldRequest request);

    InternalSlotResponse confirmSlot(
            Long slotId,
            SlotConfirmationRequest request);

    InternalSlotResponse releaseSlot(
            Long slotId,
            SlotReleaseRequest request);

    int releaseExpiredHolds();
    
}
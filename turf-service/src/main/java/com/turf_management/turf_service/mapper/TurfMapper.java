package com.turf_management.turf_service.mapper;

import org.springframework.stereotype.Component;

import com.turf_management.turf_service.dto.TimeSlotResponse;
import com.turf_management.turf_service.dto.TurfRequest;
import com.turf_management.turf_service.dto.TurfResponse;
import com.turf_management.turf_service.dto.internal.InternalSlotResponse;
import com.turf_management.turf_service.entity.TimeSlot;
import com.turf_management.turf_service.entity.Turf;

@Component
public class TurfMapper {

    public Turf toEntity(
            TurfRequest request,
            Long ownerId) {

        return Turf.builder()
                .name(request.getName().trim())
                .location(request.getLocation().trim())
                .ownerId(ownerId)
                .build();
    }

    public TurfResponse toTurfResponse(
            Turf turf) {

        return TurfResponse.builder()
                .turfId(turf.getId())
                .name(turf.getName())
                .location(turf.getLocation())
                .ownerId(turf.getOwnerId())
                .build();
    }

    public TimeSlotResponse toTimeSlotResponse(
            TimeSlot slot) {

        return TimeSlotResponse.builder()
                .slotId(slot.getId())
                .turfId(slot.getTurf().getId())
                .date(slot.getDate())
                .startTime(slot.getStartTime())
                .endTime(slot.getEndTime())
                .price(slot.getPrice())
                .status(slot.getStatus())
                .build();
    }
    
    
    public InternalSlotResponse toInternalSlotResponse(
            TimeSlot slot) {

        return InternalSlotResponse.builder()
                .slotId(slot.getId())
                .turfId(slot.getTurf().getId())
                .price(slot.getPrice())
                .date(slot.getDate())
                .startTime(slot.getStartTime())
                .endTime(slot.getEndTime())
                .status(slot.getStatus())
                .heldByBookingId(
                        slot.getHeldByBookingId()
                )
                .holdExpiresAt(
                        slot.getHoldExpiresAt()
                )
                .build();
    }
    
}
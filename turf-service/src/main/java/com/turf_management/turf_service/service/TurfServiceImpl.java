package com.turf_management.turf_service.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.turf_management.turf_service.dto.TimeSlotRequest;
import com.turf_management.turf_service.dto.TimeSlotResponse;
import com.turf_management.turf_service.dto.TurfRequest;
import com.turf_management.turf_service.dto.TurfResponse;
import com.turf_management.turf_service.dto.UpdateSlotStatusRequest;
import com.turf_management.turf_service.dto.internal.InternalSlotResponse;
import com.turf_management.turf_service.dto.internal.SlotConfirmationRequest;
import com.turf_management.turf_service.dto.internal.SlotHoldRequest;
import com.turf_management.turf_service.dto.internal.SlotReleaseRequest;
import com.turf_management.turf_service.entity.SlotStatus;
import com.turf_management.turf_service.entity.TimeSlot;
import com.turf_management.turf_service.entity.Turf;
import com.turf_management.turf_service.exception.InvalidSlotStatusException;
import com.turf_management.turf_service.exception.InvalidTimeSlotException;
import com.turf_management.turf_service.exception.SlotAcquisitionException;
import com.turf_management.turf_service.exception.SlotStateConflictException;
import com.turf_management.turf_service.exception.TimeSlotNotFoundException;
import com.turf_management.turf_service.exception.TurfNotFoundException;
import com.turf_management.turf_service.mapper.TurfMapper;
import com.turf_management.turf_service.repository.TimeSlotRepository;
import com.turf_management.turf_service.repository.TurfRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TurfServiceImpl implements TurfService {

    private static final String ADMIN_ROLE = "ADMIN";

    private final TurfRepository turfRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final TurfMapper turfMapper;

    @Override
    @Transactional
    public TurfResponse addTurf(
            Long ownerId,
            TurfRequest request) {

        Turf turf = turfMapper.toEntity(
                request,
                ownerId
        );

        Turf savedTurf =
                turfRepository.save(turf);

        return turfMapper.toTurfResponse(savedTurf);
    }

    @Override
    @Transactional(readOnly = true)
    public TurfResponse getTurfById(Long turfId) {

        Turf turf = findTurfById(turfId);

        return turfMapper.toTurfResponse(turf);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TurfResponse> getAllTurfs() {
//System.out.println("Findinf");
        return turfRepository.findAll()
                .stream()
                .map(turfMapper::toTurfResponse)
                .toList();
    }

    @Override
    @Transactional
    public TurfResponse updateTurf(
            Long turfId,
            Long authenticatedAccountId,
            String authenticatedRole,
            TurfRequest request) {

        Turf turf = findTurfById(turfId);

        verifyTurfOwnership(
                turf,
                authenticatedAccountId,
                authenticatedRole
        );

        turf.setName(request.getName().trim());
        turf.setLocation(request.getLocation().trim());

        /*
         * Do not modify ownerId here.
         * Turf ownership must not be transferred through
         * a normal turf-update request.
         */

        Turf updatedTurf =
                turfRepository.save(turf);

        return turfMapper.toTurfResponse(updatedTurf);
    }

    @Override
    @Transactional
    public void deleteTurf(
            Long turfId,
            Long authenticatedAccountId,
            String authenticatedRole) {

        Turf turf = findTurfById(turfId);

        verifyTurfOwnership(
                turf,
                authenticatedAccountId,
                authenticatedRole
        );

        turfRepository.delete(turf);
    }

    @Override
    @Transactional
    public TimeSlotResponse addSlot(
            Long turfId,
            Long authenticatedAccountId,
            String authenticatedRole,
            TimeSlotRequest request) {

        Turf turf = findTurfById(turfId);

        verifyTurfOwnership(
                turf,
                authenticatedAccountId,
                authenticatedRole
        );

        validateTimeSlot(request);

        TimeSlot slot = TimeSlot.builder()
                .date(request.getDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .status(SlotStatus.AVAILABLE)
                .heldByBookingId(null)
                .holdExpiresAt(null)
                .price(request.getPrice())
                .turf(turf)
                .build();

        TimeSlot savedSlot =
                timeSlotRepository.save(slot);

        return turfMapper.toTimeSlotResponse(savedSlot);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimeSlotResponse> getAvailableSlots(
            Long turfId,
            LocalDate date) {

        /*
         * Return 404 if the caller sends a nonexistent turf ID,
         * instead of returning an ambiguous empty list.
         */
        findTurfById(turfId);

        return timeSlotRepository
                .findByTurf_IdAndDateAndStatus(
                        turfId,
                        date,
                        SlotStatus.AVAILABLE
                )
                .stream()
                .map(turfMapper::toTimeSlotResponse)
                .toList();
    }

    private Turf findTurfById(Long turfId) {

        return turfRepository.findById(turfId)
                .orElseThrow(() ->
                        new TurfNotFoundException(
                                "Turf not found with ID: "
                                        + turfId
                        )
                );
    }

    private void verifyTurfOwnership(
            Turf turf,
            Long authenticatedAccountId,
            String authenticatedRole) {

        boolean isAdmin =
                ADMIN_ROLE.equals(authenticatedRole);

        boolean isOwner =
                turf.getOwnerId().equals(
                        authenticatedAccountId
                );

        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException(
                    "You can manage only your own turf"
            );
        }
    }

    private void validateTimeSlot(
            TimeSlotRequest request) {

        if (!request.getEndTime()
                .isAfter(request.getStartTime())) {

            throw new InvalidTimeSlotException(
                    "End time must be after start time"
            );
        }
    }

    @Override
    @Transactional
    public TimeSlotResponse updateSlotStatus(
            Long turfId,
            Long slotId,
            Long authenticatedAccountId,
            String authenticatedRole,
            UpdateSlotStatusRequest request) {

        Turf turf = findTurfById(turfId);

        verifyTurfOwnership(
                turf,
                authenticatedAccountId,
                authenticatedRole
        );

        TimeSlot slot = findSlotForTurf(
                turfId,
                slotId
        );

        SlotStatus requestedStatus =
                request.getStatus();
        
        if (requestedStatus == SlotStatus.BOOKED
                || requestedStatus == SlotStatus.HELD) {

            throw new InvalidSlotStatusException(
                    "HELD and BOOKED statuses can be assigned only through the booking workflow"
            );
        }
        
        if (slot.getStatus() == SlotStatus.BOOKED
                || slot.getStatus() == SlotStatus.HELD) {

            throw new InvalidSlotStatusException(
                    "A held or booked slot cannot be changed through the owner status endpoint"
            );
        }
        
        if (slot.getStatus() == SlotStatus.BOOKED) {
            throw new InvalidSlotStatusException(
                    "A booked slot cannot be made available or unavailable"
            );
        }

        slot.setStatus(requestedStatus);

        TimeSlot updatedSlot =
                timeSlotRepository.save(slot);

        return turfMapper.toTimeSlotResponse(
                updatedSlot
        );
    }


    @Override
    @Transactional
    public void deleteSlot(
            Long turfId,
            Long slotId,
            Long authenticatedAccountId,
            String authenticatedRole) {

        Turf turf = findTurfById(turfId);

        verifyTurfOwnership(
                turf,
                authenticatedAccountId,
                authenticatedRole
        );

        TimeSlot slot = findSlotForTurf(
                turfId,
                slotId
        );

        if (slot.getStatus() == SlotStatus.BOOKED) {
            throw new InvalidSlotStatusException(
                    "A booked slot cannot be deleted"
            );
        }

        timeSlotRepository.delete(slot);
    }
    
    private TimeSlot findSlotForTurf(
            Long turfId,
            Long slotId) {

        return timeSlotRepository
                .findByIdAndTurf_Id(
                        slotId,
                        turfId
                )
                .orElseThrow(() ->
                        new TimeSlotNotFoundException(
                                "Slot not found with ID "
                                        + slotId
                                        + " for turf ID "
                                        + turfId
                        )
                );
    }
    
    @Override
    @Transactional(readOnly = true)
    public InternalSlotResponse getInternalSlotDetails(
            Long slotId) {

        TimeSlot slot = findSlotById(slotId);

        return turfMapper.toInternalSlotResponse(slot);
    }
    
    @Override
    @Transactional
    public InternalSlotResponse holdSlot(
            Long slotId,
            SlotHoldRequest request) {

        validateHoldRequest(request);

        int updatedRows = timeSlotRepository.acquireSlot(
                slotId,
                request.getBookingId().toString(),
                request.getHoldExpiresAt(),
                SlotStatus.AVAILABLE,
                SlotStatus.HELD
        );

        if (updatedRows == 0) {
            throw new SlotAcquisitionException(
                    "Slot is unavailable, already held, booked, or does not exist"
            );
        }

        TimeSlot heldSlot = findSlotById(slotId);

        return turfMapper.toInternalSlotResponse(heldSlot);
    }
    
    
    @Override
    @Transactional
    public InternalSlotResponse confirmSlot(
            Long slotId,
            SlotConfirmationRequest request) {

        int updatedRows = timeSlotRepository.confirmSlot(
                slotId,
                request.getBookingId().toString(),
                SlotStatus.HELD,
                SlotStatus.BOOKED
        );

        if (updatedRows == 0) {
            throw new SlotStateConflictException(
                    "Slot cannot be confirmed because it is not held by this booking"
            );
        }

        TimeSlot bookedSlot = findSlotById(slotId);

        return turfMapper.toInternalSlotResponse(bookedSlot);
    }
    
    
    @Override
    @Transactional
    public InternalSlotResponse releaseSlot(
            Long slotId,
            SlotReleaseRequest request) {

        int updatedRows = timeSlotRepository.releaseSlot(
                slotId,
                request.getBookingId().toString(),
                SlotStatus.HELD,
                SlotStatus.AVAILABLE
        );

        if (updatedRows == 0) {
            throw new SlotStateConflictException(
                    "Slot cannot be released because it is not held by this booking"
            );
        }

        TimeSlot releasedSlot = findSlotById(slotId);

        return turfMapper.toInternalSlotResponse(releasedSlot);
    }
    
    @Override
    @Transactional
    public int releaseExpiredHolds() {

        return timeSlotRepository.releaseExpiredHolds(
                SlotStatus.HELD,
                SlotStatus.AVAILABLE
        );
    }
    
    
    private TimeSlot findSlotById(Long slotId) {

        return timeSlotRepository.findById(slotId)
                .orElseThrow(() ->
                        new TimeSlotNotFoundException(
                                "Slot not found with ID: " + slotId
                        )
                );
    }
    
    private void validateHoldRequest(
            SlotHoldRequest request) {

        if (!request.getHoldExpiresAt()
                .isAfter(LocalDateTime.now())) {

            throw new SlotAcquisitionException(
                    "Hold expiry time must be in the future"
            );
        }
    }
    
}
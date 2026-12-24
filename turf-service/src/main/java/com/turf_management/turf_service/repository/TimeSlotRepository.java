package com.turf_management.turf_service.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.turf_management.turf_service.entity.SlotStatus;
import com.turf_management.turf_service.entity.TimeSlot;

public interface TimeSlotRepository
        extends JpaRepository<TimeSlot, Long> {
	
    Optional<TimeSlot> findByIdAndTurf_Id(
            Long slotId,
            Long turfId);
	
    List<TimeSlot> findByTurf_IdAndDateAndStatus(
            Long turfId,
            LocalDate date,
            SlotStatus status);
    

    /*
     * AVAILABLE -> HELD
     *
     * Only one concurrent request can update the row because the
     * WHERE clause requires the current status to be AVAILABLE.
     */
    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE TimeSlot slot
               SET slot.status = :heldStatus,
                   slot.heldByBookingId = :bookingId,
                   slot.holdExpiresAt = :holdExpiresAt
             WHERE slot.id = :slotId
               AND slot.status = :availableStatus
            """)
    int acquireSlot(
            @Param("slotId") Long slotId,
            @Param("bookingId") String bookingId,
            @Param("holdExpiresAt")
            LocalDateTime holdExpiresAt,
            @Param("availableStatus")
            SlotStatus availableStatus,
            @Param("heldStatus")
            SlotStatus heldStatus);

    /*
     * HELD -> BOOKED
     *
     * Confirmation succeeds only when this booking still owns
     * the hold.
     */
    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE TimeSlot slot
               SET slot.status = :bookedStatus,
                   slot.holdExpiresAt = NULL
             WHERE slot.id = :slotId
               AND slot.status = :heldStatus
               AND slot.heldByBookingId = :bookingId
            """)
    int confirmSlot(
            @Param("slotId") Long slotId,
            @Param("bookingId") String bookingId,
            @Param("heldStatus")
            SlotStatus heldStatus,
            @Param("bookedStatus")
            SlotStatus bookedStatus);

    /*
     * HELD -> AVAILABLE
     *
     * Release succeeds only when this booking still owns
     * the hold.
     */
    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE TimeSlot slot
               SET slot.status = :availableStatus,
                   slot.heldByBookingId = NULL,
                   slot.holdExpiresAt = NULL
             WHERE slot.id = :slotId
               AND slot.status = :heldStatus
               AND slot.heldByBookingId = :bookingId
            """)
    int releaseSlot(
            @Param("slotId") Long slotId,
            @Param("bookingId") String bookingId,
            @Param("heldStatus")
            SlotStatus heldStatus,
            @Param("availableStatus")
            SlotStatus availableStatus);

    /*
     * Releases orphaned expired holds.
     *
     * CURRENT_TIMESTAMP is evaluated by the database.
     */
    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE TimeSlot slot
               SET slot.status = :availableStatus,
                   slot.heldByBookingId = NULL,
                   slot.holdExpiresAt = NULL
             WHERE slot.status = :heldStatus
               AND slot.holdExpiresAt IS NOT NULL
               AND slot.holdExpiresAt <= CURRENT_TIMESTAMP
            """)
    int releaseExpiredHolds(
            @Param("heldStatus")
            SlotStatus heldStatus,
            @Param("availableStatus")
            SlotStatus availableStatus);
}
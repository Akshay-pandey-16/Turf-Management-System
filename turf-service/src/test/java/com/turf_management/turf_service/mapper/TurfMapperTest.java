package com.turf_management.turf_service.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.turf_management.turf_service.dto.TimeSlotResponse;
import com.turf_management.turf_service.dto.TurfRequest;
import com.turf_management.turf_service.dto.TurfResponse;
import com.turf_management.turf_service.dto.internal.InternalSlotResponse;
import com.turf_management.turf_service.entity.SlotStatus;
import com.turf_management.turf_service.entity.TimeSlot;
import com.turf_management.turf_service.entity.Turf;

class TurfMapperTest {

    private TurfMapper turfMapper;

    @BeforeEach
    void setUp() {
        turfMapper = new TurfMapper();
    }

    @Test
    void shouldMapTurfRequestToEntity() {

        TurfRequest request =
                TurfRequest.builder()
                        .name(
                                "  Bruno Sports Arena  "
                        )
                        .location(
                                "  Velachery, Chennai  "
                        )
                        .build();

        Turf turf =
                turfMapper.toEntity(
                        request,
                        14L
                );

        assertNull(turf.getId());

        assertEquals(
                "Bruno Sports Arena",
                turf.getName()
        );

        assertEquals(
                "Velachery, Chennai",
                turf.getLocation()
        );

        assertEquals(
                14L,
                turf.getOwnerId()
        );
    }

    @Test
    void shouldMapTurfEntityToResponse() {

        Turf turf =
                Turf.builder()
                        .id(1L)
                        .name("Bruno Sports Arena")
                        .location(
                                "Velachery, Chennai"
                        )
                        .ownerId(14L)
                        .build();

        TurfResponse response =
                turfMapper.toTurfResponse(turf);

        assertEquals(1L, response.getTurfId());

        assertEquals(
                "Bruno Sports Arena",
                response.getName()
        );

        assertEquals(
                "Velachery, Chennai",
                response.getLocation()
        );

        assertEquals(14L, response.getOwnerId());
    }

    @Test
    void shouldMapTimeSlotToExternalResponse() {

        Turf turf =
                Turf.builder()
                        .id(1L)
                        .name("Arena")
                        .location("Chennai")
                        .ownerId(14L)
                        .build();

        TimeSlot slot =
                TimeSlot.builder()
                        .id(5L)
                        .date(
                                LocalDate.of(
                                        2026,
                                        11,
                                        25
                                )
                        )
                        .startTime(
                                LocalTime.of(10, 0)
                        )
                        .endTime(
                                LocalTime.of(11, 0)
                        )
                        .price(
                                new BigDecimal(
                                        "1200.00"
                                )
                        )
                        .status(
                                SlotStatus.AVAILABLE
                        )
                        .turf(turf)
                        .build();

        TimeSlotResponse response =
                turfMapper.toTimeSlotResponse(slot);

        assertEquals(5L, response.getSlotId());
        assertEquals(1L, response.getTurfId());

        assertEquals(
                new BigDecimal("1200.00"),
                response.getPrice()
        );

        assertEquals(
                SlotStatus.AVAILABLE,
                response.getStatus()
        );
    }

    @Test
    void shouldMapTimeSlotToInternalResponse() {

        LocalDateTime expiry =
                LocalDateTime.now()
                        .plusMinutes(2);

        Turf turf =
                Turf.builder()
                        .id(1L)
                        .name("Arena")
                        .location("Chennai")
                        .ownerId(14L)
                        .build();

        TimeSlot slot =
                TimeSlot.builder()
                        .id(5L)
                        .date(
                                LocalDate.now()
                                        .plusDays(1)
                        )
                        .startTime(
                                LocalTime.of(10, 0)
                        )
                        .endTime(
                                LocalTime.of(11, 0)
                        )
                        .price(
                                new BigDecimal(
                                        "1200.00"
                                )
                        )
                        .status(SlotStatus.HELD)
                        .heldByBookingId(
                                "550e8400-e29b-41d4-a716-446655440001"
                        )
                        .holdExpiresAt(expiry)
                        .turf(turf)
                        .build();

        InternalSlotResponse response =
                turfMapper
                        .toInternalSlotResponse(
                                slot
                        );

        assertEquals(5L, response.getSlotId());
        assertEquals(1L, response.getTurfId());

        assertEquals(
                SlotStatus.HELD,
                response.getStatus()
        );

        assertEquals(
                "550e8400-e29b-41d4-a716-446655440001",
                response.getHeldByBookingId()
        );

        assertEquals(
                expiry,
                response.getHoldExpiresAt()
        );
    }
}
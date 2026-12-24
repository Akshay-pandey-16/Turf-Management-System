package com.turf_management.turf_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;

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

@ExtendWith(MockitoExtension.class)
class TurfServiceImplTest {

    private static final Long TURF_ID = 1L;
    private static final Long SLOT_ID = 5L;

    private static final Long OWNER_ACCOUNT_ID = 14L;
    private static final Long OTHER_ACCOUNT_ID = 99L;

    private static final String OWNER_ROLE = "OWNER";
    private static final String ADMIN_ROLE = "ADMIN";

    private static final UUID BOOKING_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440001"
            );

    private static final BigDecimal PRICE =
            new BigDecimal("1200.00");

    @Mock
    private TurfRepository turfRepository;

    @Mock
    private TimeSlotRepository timeSlotRepository;

    @Mock
    private TurfMapper turfMapper;

    private TurfServiceImpl turfService;

    @BeforeEach
    void setUp() {

        turfService = new TurfServiceImpl(
                turfRepository,
                timeSlotRepository,
                turfMapper
        );
    }

    @Nested
    @DisplayName("Add turf")
    class AddTurfTests {

        @Test
        @DisplayName(
                "should map, save and return a new turf"
        )
        void shouldAddTurfSuccessfully() {

            TurfRequest request =
                    createTurfRequest();

            Turf mappedTurf =
                    createTurf();

            mappedTurf.setId(null);

            Turf savedTurf =
                    createTurf();

            TurfResponse expectedResponse =
                    createTurfResponse();

            when(
                    turfMapper.toEntity(
                            request,
                            OWNER_ACCOUNT_ID
                    )
            ).thenReturn(mappedTurf);

            when(
                    turfRepository.save(mappedTurf)
            ).thenReturn(savedTurf);

            when(
                    turfMapper.toTurfResponse(
                            savedTurf
                    )
            ).thenReturn(expectedResponse);

            TurfResponse actualResponse =
                    turfService.addTurf(
                            OWNER_ACCOUNT_ID,
                            request
                    );

            assertNotNull(actualResponse);
            assertSame(
                    expectedResponse,
                    actualResponse
            );

            assertEquals(
                    TURF_ID,
                    actualResponse.getTurfId()
            );

            assertEquals(
                    OWNER_ACCOUNT_ID,
                    actualResponse.getOwnerId()
            );

            verify(turfMapper)
                    .toEntity(
                            request,
                            OWNER_ACCOUNT_ID
                    );

            verify(turfRepository)
                    .save(mappedTurf);

            verify(turfMapper)
                    .toTurfResponse(savedTurf);
        }
    }

    @Nested
    @DisplayName("Get turfs")
    class GetTurfTests {

        @Test
        @DisplayName(
                "should return turf when turf exists"
        )
        void shouldReturnTurfById() {

            Turf turf = createTurf();

            TurfResponse expectedResponse =
                    createTurfResponse();

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            when(
                    turfMapper.toTurfResponse(turf)
            ).thenReturn(expectedResponse);

            TurfResponse actualResponse =
                    turfService.getTurfById(TURF_ID);

            assertSame(
                    expectedResponse,
                    actualResponse
            );

            verify(turfRepository)
                    .findById(TURF_ID);

            verify(turfMapper)
                    .toTurfResponse(turf);
        }

        @Test
        @DisplayName(
                "should throw when turf does not exist"
        )
        void shouldThrowWhenTurfNotFound() {

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.empty());

            TurfNotFoundException exception =
                    assertThrows(
                            TurfNotFoundException.class,
                            () ->
                                    turfService
                                            .getTurfById(
                                                    TURF_ID
                                            )
                    );

            assertEquals(
                    "Turf not found with ID: "
                            + TURF_ID,
                    exception.getMessage()
            );

            verifyNoInteractions(turfMapper);
        }

        @Test
        @DisplayName(
                "should map and return all turfs"
        )
        void shouldReturnAllTurfs() {

            Turf firstTurf = createTurf();

            Turf secondTurf =
                    Turf.builder()
                            .id(2L)
                            .name("Second Sports Arena")
                            .location("Chennai")
                            .ownerId(15L)
                            .build();

            TurfResponse firstResponse =
                    createTurfResponse();

            TurfResponse secondResponse =
                    TurfResponse.builder()
                            .turfId(2L)
                            .name("Second Sports Arena")
                            .location("Chennai")
                            .ownerId(15L)
                            .build();

            when(
                    turfRepository.findAll()
            ).thenReturn(
                    List.of(
                            firstTurf,
                            secondTurf
                    )
            );

            when(
                    turfMapper.toTurfResponse(
                            firstTurf
                    )
            ).thenReturn(firstResponse);

            when(
                    turfMapper.toTurfResponse(
                            secondTurf
                    )
            ).thenReturn(secondResponse);

            List<TurfResponse> responses =
                    turfService.getAllTurfs();

            assertEquals(2, responses.size());

            assertSame(
                    firstResponse,
                    responses.get(0)
            );

            assertSame(
                    secondResponse,
                    responses.get(1)
            );
        }

        @Test
        @DisplayName(
                "should return empty list when no turfs exist"
        )
        void shouldReturnEmptyTurfList() {

            when(
                    turfRepository.findAll()
            ).thenReturn(List.of());

            List<TurfResponse> responses =
                    turfService.getAllTurfs();

            assertNotNull(responses);
            assertTrue(responses.isEmpty());

            verifyNoInteractions(turfMapper);
        }
    }

    @Nested
    @DisplayName("Update turf")
    class UpdateTurfTests {

        @Test
        @DisplayName(
                "should allow owner to update turf"
        )
        void shouldAllowOwnerToUpdateTurf() {

            Turf turf = createTurf();

            TurfRequest request =
                    TurfRequest.builder()
                            .name(
                                    "  Updated Sports Arena  "
                            )
                            .location(
                                    "  Updated Chennai Location  "
                            )
                            .build();

            TurfResponse expectedResponse =
                    TurfResponse.builder()
                            .turfId(TURF_ID)
                            .name(
                                    "Updated Sports Arena"
                            )
                            .location(
                                    "Updated Chennai Location"
                            )
                            .ownerId(
                                    OWNER_ACCOUNT_ID
                            )
                            .build();

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            when(
                    turfRepository.save(turf)
            ).thenReturn(turf);

            when(
                    turfMapper.toTurfResponse(turf)
            ).thenReturn(expectedResponse);

            TurfResponse response =
                    turfService.updateTurf(
                            TURF_ID,
                            OWNER_ACCOUNT_ID,
                            OWNER_ROLE,
                            request
                    );

            assertSame(
                    expectedResponse,
                    response
            );

            assertEquals(
                    "Updated Sports Arena",
                    turf.getName()
            );

            assertEquals(
                    "Updated Chennai Location",
                    turf.getLocation()
            );

            /*
             * Ownership must remain unchanged.
             */
            assertEquals(
                    OWNER_ACCOUNT_ID,
                    turf.getOwnerId()
            );

            verify(turfRepository).save(turf);
        }

        @Test
        @DisplayName(
                "should allow Admin to update another owner's turf"
        )
        void shouldAllowAdminToUpdateTurf() {

            Turf turf = createTurf();

            TurfRequest request =
                    TurfRequest.builder()
                            .name("Admin Updated Arena")
                            .location("Chennai")
                            .build();

            TurfResponse response =
                    TurfResponse.builder()
                            .turfId(TURF_ID)
                            .name("Admin Updated Arena")
                            .location("Chennai")
                            .ownerId(
                                    OWNER_ACCOUNT_ID
                            )
                            .build();

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            when(
                    turfRepository.save(turf)
            ).thenReturn(turf);

            when(
                    turfMapper.toTurfResponse(turf)
            ).thenReturn(response);

            TurfResponse actualResponse =
                    turfService.updateTurf(
                            TURF_ID,
                            OTHER_ACCOUNT_ID,
                            ADMIN_ROLE,
                            request
                    );

            assertSame(response, actualResponse);

            assertEquals(
                    OWNER_ACCOUNT_ID,
                    turf.getOwnerId()
            );
        }

        @Test
        @DisplayName(
                "should reject different owner updating turf"
        )
        void shouldRejectDifferentOwner() {

            Turf turf = createTurf();

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            AccessDeniedException exception =
                    assertThrows(
                            AccessDeniedException.class,
                            () ->
                                    turfService.updateTurf(
                                            TURF_ID,
                                            OTHER_ACCOUNT_ID,
                                            OWNER_ROLE,
                                            createTurfRequest()
                                    )
                    );

            assertEquals(
                    "You can manage only your own turf",
                    exception.getMessage()
            );

            verify(turfRepository, never())
                    .save(any(Turf.class));

            verifyNoInteractions(turfMapper);
        }
    }

    @Nested
    @DisplayName("Delete turf")
    class DeleteTurfTests {

        @Test
        @DisplayName(
                "should allow owner to delete turf"
        )
        void shouldDeleteOwnedTurf() {

            Turf turf = createTurf();

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            turfService.deleteTurf(
                    TURF_ID,
                    OWNER_ACCOUNT_ID,
                    OWNER_ROLE
            );

            verify(turfRepository).delete(turf);
        }

        @Test
        @DisplayName(
                "should allow Admin to delete turf"
        )
        void shouldAllowAdminToDeleteTurf() {

            Turf turf = createTurf();

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            turfService.deleteTurf(
                    TURF_ID,
                    OTHER_ACCOUNT_ID,
                    ADMIN_ROLE
            );

            verify(turfRepository).delete(turf);
        }

        @Test
        @DisplayName(
                "should reject another owner deleting turf"
        )
        void shouldRejectUnauthorizedDelete() {

            Turf turf = createTurf();

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            assertThrows(
                    AccessDeniedException.class,
                    () ->
                            turfService.deleteTurf(
                                    TURF_ID,
                                    OTHER_ACCOUNT_ID,
                                    OWNER_ROLE
                            )
            );

            verify(turfRepository, never())
                    .delete(any(Turf.class));
        }
    }

    @Nested
    @DisplayName("Add time slot")
    class AddTimeSlotTests {

        @Test
        @DisplayName(
                "should create an available slot"
        )
        void shouldAddSlotSuccessfully() {

            Turf turf = createTurf();

            TimeSlotRequest request =
                    createTimeSlotRequest();

            TimeSlotResponse expectedResponse =
                    createTimeSlotResponse(
                            SlotStatus.AVAILABLE
                    );

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            when(
                    timeSlotRepository.save(
                            any(TimeSlot.class)
                    )
            ).thenAnswer(invocation -> {

                TimeSlot slot =
                        invocation.getArgument(0);

                slot.setId(SLOT_ID);

                return slot;
            });

            when(
                    turfMapper.toTimeSlotResponse(
                            any(TimeSlot.class)
                    )
            ).thenReturn(expectedResponse);

            TimeSlotResponse response =
                    turfService.addSlot(
                            TURF_ID,
                            OWNER_ACCOUNT_ID,
                            OWNER_ROLE,
                            request
                    );

            assertSame(
                    expectedResponse,
                    response
            );

            ArgumentCaptor<TimeSlot> slotCaptor =
                    ArgumentCaptor.forClass(
                            TimeSlot.class
                    );

            verify(timeSlotRepository)
                    .save(slotCaptor.capture());

            TimeSlot savedSlot =
                    slotCaptor.getValue();

            assertEquals(
                    request.getDate(),
                    savedSlot.getDate()
            );

            assertEquals(
                    request.getStartTime(),
                    savedSlot.getStartTime()
            );

            assertEquals(
                    request.getEndTime(),
                    savedSlot.getEndTime()
            );

            assertEquals(
                    PRICE,
                    savedSlot.getPrice()
            );

            assertEquals(
                    SlotStatus.AVAILABLE,
                    savedSlot.getStatus()
            );

            assertSame(
                    turf,
                    savedSlot.getTurf()
            );

            assertEquals(
                    null,
                    savedSlot.getHeldByBookingId()
            );

            assertEquals(
                    null,
                    savedSlot.getHoldExpiresAt()
            );
        }

        @Test
        @DisplayName(
                "should reject slot when end time is before start time"
        )
        void shouldRejectEndTimeBeforeStartTime() {

            Turf turf = createTurf();

            TimeSlotRequest request =
                    createTimeSlotRequest();

            request.setStartTime(
                    LocalTime.of(12, 0)
            );

            request.setEndTime(
                    LocalTime.of(11, 0)
            );

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            InvalidTimeSlotException exception =
                    assertThrows(
                            InvalidTimeSlotException.class,
                            () ->
                                    turfService.addSlot(
                                            TURF_ID,
                                            OWNER_ACCOUNT_ID,
                                            OWNER_ROLE,
                                            request
                                    )
                    );

            assertEquals(
                    "End time must be after start time",
                    exception.getMessage()
            );

            verify(timeSlotRepository, never())
                    .save(any(TimeSlot.class));
        }

        @Test
        @DisplayName(
                "should reject slot when start and end times are equal"
        )
        void shouldRejectEqualStartAndEndTimes() {

            Turf turf = createTurf();

            TimeSlotRequest request =
                    createTimeSlotRequest();

            request.setStartTime(
                    LocalTime.of(10, 0)
            );

            request.setEndTime(
                    LocalTime.of(10, 0)
            );

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            assertThrows(
                    InvalidTimeSlotException.class,
                    () ->
                            turfService.addSlot(
                                    TURF_ID,
                                    OWNER_ACCOUNT_ID,
                                    OWNER_ROLE,
                                    request
                            )
            );

            verify(timeSlotRepository, never())
                    .save(any(TimeSlot.class));
        }

        @Test
        @DisplayName(
                "should reject another owner creating slot"
        )
        void shouldRejectUnauthorizedSlotCreation() {

            Turf turf = createTurf();

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            assertThrows(
                    AccessDeniedException.class,
                    () ->
                            turfService.addSlot(
                                    TURF_ID,
                                    OTHER_ACCOUNT_ID,
                                    OWNER_ROLE,
                                    createTimeSlotRequest()
                            )
            );

            verify(timeSlotRepository, never())
                    .save(any(TimeSlot.class));
        }
    }

    @Nested
    @DisplayName("Get available slots")
    class GetAvailableSlotsTests {

        @Test
        @DisplayName(
                "should return available slots for turf and date"
        )
        void shouldReturnAvailableSlots() {

            Turf turf = createTurf();

            LocalDate date =
                    LocalDate.now().plusDays(1);

            TimeSlot slot = createTimeSlot();

            TimeSlotResponse expectedResponse =
                    createTimeSlotResponse(
                            SlotStatus.AVAILABLE
                    );

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            when(
                    timeSlotRepository
                            .findByTurf_IdAndDateAndStatus(
                                    TURF_ID,
                                    date,
                                    SlotStatus.AVAILABLE
                            )
            ).thenReturn(List.of(slot));

            when(
                    turfMapper.toTimeSlotResponse(slot)
            ).thenReturn(expectedResponse);

            List<TimeSlotResponse> responses =
                    turfService.getAvailableSlots(
                            TURF_ID,
                            date
                    );

            assertEquals(1, responses.size());

            assertSame(
                    expectedResponse,
                    responses.get(0)
            );

            verify(
                    timeSlotRepository
            ).findByTurf_IdAndDateAndStatus(
                    TURF_ID,
                    date,
                    SlotStatus.AVAILABLE
            );
        }

        @Test
        @DisplayName(
                "should return empty list when no available slots exist"
        )
        void shouldReturnEmptyAvailableSlotList() {

            Turf turf = createTurf();

            LocalDate date =
                    LocalDate.now().plusDays(1);

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            when(
                    timeSlotRepository
                            .findByTurf_IdAndDateAndStatus(
                                    TURF_ID,
                                    date,
                                    SlotStatus.AVAILABLE
                            )
            ).thenReturn(List.of());

            List<TimeSlotResponse> responses =
                    turfService.getAvailableSlots(
                            TURF_ID,
                            date
                    );

            assertTrue(responses.isEmpty());

            verifyNoInteractions(turfMapper);
        }

        @Test
        @DisplayName(
                "should throw when turf does not exist"
        )
        void shouldRejectMissingTurf() {

            LocalDate date =
                    LocalDate.now().plusDays(1);

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.empty());

            assertThrows(
                    TurfNotFoundException.class,
                    () ->
                            turfService
                                    .getAvailableSlots(
                                            TURF_ID,
                                            date
                                    )
            );

            verify(
                    timeSlotRepository,
                    never()
            ).findByTurf_IdAndDateAndStatus(
                    any(),
                    any(),
                    any()
            );
        }
    }

    @Nested
    @DisplayName("Update slot status")
    class UpdateSlotStatusTests {

        @Test
        @DisplayName(
                "should change available slot to unavailable"
        )
        void shouldMarkSlotUnavailable() {

            Turf turf = createTurf();

            TimeSlot slot = createTimeSlot();

            UpdateSlotStatusRequest request =
                    new UpdateSlotStatusRequest(
                            SlotStatus.UNAVAILABLE
                    );

            TimeSlotResponse expectedResponse =
                    createTimeSlotResponse(
                            SlotStatus.UNAVAILABLE
                    );

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            when(
                    timeSlotRepository
                            .findByIdAndTurf_Id(
                                    SLOT_ID,
                                    TURF_ID
                            )
            ).thenReturn(Optional.of(slot));

            when(
                    timeSlotRepository.save(slot)
            ).thenReturn(slot);

            when(
                    turfMapper.toTimeSlotResponse(slot)
            ).thenReturn(expectedResponse);

            TimeSlotResponse response =
                    turfService.updateSlotStatus(
                            TURF_ID,
                            SLOT_ID,
                            OWNER_ACCOUNT_ID,
                            OWNER_ROLE,
                            request
                    );

            assertSame(
                    expectedResponse,
                    response
            );

            assertEquals(
                    SlotStatus.UNAVAILABLE,
                    slot.getStatus()
            );

            verify(timeSlotRepository).save(slot);
        }

        @Test
        @DisplayName(
                "should change unavailable slot to available"
        )
        void shouldRestoreSlotAvailability() {

            Turf turf = createTurf();

            TimeSlot slot = createTimeSlot();

            slot.setStatus(
                    SlotStatus.UNAVAILABLE
            );

            UpdateSlotStatusRequest request =
                    new UpdateSlotStatusRequest(
                            SlotStatus.AVAILABLE
                    );

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            when(
                    timeSlotRepository
                            .findByIdAndTurf_Id(
                                    SLOT_ID,
                                    TURF_ID
                            )
            ).thenReturn(Optional.of(slot));

            when(
                    timeSlotRepository.save(slot)
            ).thenReturn(slot);

            when(
                    turfMapper.toTimeSlotResponse(slot)
            ).thenReturn(
                    createTimeSlotResponse(
                            SlotStatus.AVAILABLE
                    )
            );

            turfService.updateSlotStatus(
                    TURF_ID,
                    SLOT_ID,
                    OWNER_ACCOUNT_ID,
                    OWNER_ROLE,
                    request
            );

            assertEquals(
                    SlotStatus.AVAILABLE,
                    slot.getStatus()
            );
        }

        @Test
        @DisplayName(
                "should reject owner assigning HELD status"
        )
        void shouldRejectOwnerAssigningHeldStatus() {

            configureSlotLookup(
                    SlotStatus.AVAILABLE
            );

            UpdateSlotStatusRequest request =
                    new UpdateSlotStatusRequest(
                            SlotStatus.HELD
                    );

            InvalidSlotStatusException exception =
                    assertThrows(
                            InvalidSlotStatusException.class,
                            () ->
                                    turfService
                                            .updateSlotStatus(
                                                    TURF_ID,
                                                    SLOT_ID,
                                                    OWNER_ACCOUNT_ID,
                                                    OWNER_ROLE,
                                                    request
                                            )
                    );

            assertEquals(
                    "HELD and BOOKED statuses can be assigned only through the booking workflow",
                    exception.getMessage()
            );

            verify(timeSlotRepository, never())
                    .save(any(TimeSlot.class));
        }

        @Test
        @DisplayName(
                "should reject owner assigning BOOKED status"
        )
        void shouldRejectOwnerAssigningBookedStatus() {

            configureSlotLookup(
                    SlotStatus.AVAILABLE
            );

            UpdateSlotStatusRequest request =
                    new UpdateSlotStatusRequest(
                            SlotStatus.BOOKED
                    );

            assertThrows(
                    InvalidSlotStatusException.class,
                    () ->
                            turfService
                                    .updateSlotStatus(
                                            TURF_ID,
                                            SLOT_ID,
                                            OWNER_ACCOUNT_ID,
                                            OWNER_ROLE,
                                            request
                                    )
            );

            verify(timeSlotRepository, never())
                    .save(any(TimeSlot.class));
        }

        @Test
        @DisplayName(
                "should reject changing a held slot"
        )
        void shouldRejectChangingHeldSlot() {

            configureSlotLookup(
                    SlotStatus.HELD
            );

            UpdateSlotStatusRequest request =
                    new UpdateSlotStatusRequest(
                            SlotStatus.AVAILABLE
                    );

            InvalidSlotStatusException exception =
                    assertThrows(
                            InvalidSlotStatusException.class,
                            () ->
                                    turfService
                                            .updateSlotStatus(
                                                    TURF_ID,
                                                    SLOT_ID,
                                                    OWNER_ACCOUNT_ID,
                                                    OWNER_ROLE,
                                                    request
                                            )
                    );

            assertEquals(
                    "A held or booked slot cannot be changed through the owner status endpoint",
                    exception.getMessage()
            );
        }

        @Test
        @DisplayName(
                "should reject changing a booked slot"
        )
        void shouldRejectChangingBookedSlot() {

            configureSlotLookup(
                    SlotStatus.BOOKED
            );

            UpdateSlotStatusRequest request =
                    new UpdateSlotStatusRequest(
                            SlotStatus.UNAVAILABLE
                    );

            assertThrows(
                    InvalidSlotStatusException.class,
                    () ->
                            turfService
                                    .updateSlotStatus(
                                            TURF_ID,
                                            SLOT_ID,
                                            OWNER_ACCOUNT_ID,
                                            OWNER_ROLE,
                                            request
                                    )
            );

            verify(timeSlotRepository, never())
                    .save(any(TimeSlot.class));
        }

        @Test
        @DisplayName(
                "should throw when slot does not belong to turf"
        )
        void shouldThrowWhenSlotNotFoundForTurf() {

            Turf turf = createTurf();

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            when(
                    timeSlotRepository
                            .findByIdAndTurf_Id(
                                    SLOT_ID,
                                    TURF_ID
                            )
            ).thenReturn(Optional.empty());

            TimeSlotNotFoundException exception =
                    assertThrows(
                            TimeSlotNotFoundException.class,
                            () ->
                                    turfService
                                            .updateSlotStatus(
                                                    TURF_ID,
                                                    SLOT_ID,
                                                    OWNER_ACCOUNT_ID,
                                                    OWNER_ROLE,
                                                    new UpdateSlotStatusRequest(
                                                            SlotStatus.UNAVAILABLE
                                                    )
                                            )
                    );

            assertEquals(
                    "Slot not found with ID "
                            + SLOT_ID
                            + " for turf ID "
                            + TURF_ID,
                    exception.getMessage()
            );
        }
    }

    @Nested
    @DisplayName("Delete slot")
    class DeleteSlotTests {

        @Test
        @DisplayName(
                "should delete available slot"
        )
        void shouldDeleteAvailableSlot() {

            configureSlotLookup(
                    SlotStatus.AVAILABLE
            );

            turfService.deleteSlot(
                    TURF_ID,
                    SLOT_ID,
                    OWNER_ACCOUNT_ID,
                    OWNER_ROLE
            );

            verify(timeSlotRepository)
                    .delete(any(TimeSlot.class));
        }

        @Test
        @DisplayName(
                "should reject deleting booked slot"
        )
        void shouldRejectDeletingBookedSlot() {

            configureSlotLookup(
                    SlotStatus.BOOKED
            );

            InvalidSlotStatusException exception =
                    assertThrows(
                            InvalidSlotStatusException.class,
                            () ->
                                    turfService.deleteSlot(
                                            TURF_ID,
                                            SLOT_ID,
                                            OWNER_ACCOUNT_ID,
                                            OWNER_ROLE
                                    )
                    );

            assertEquals(
                    "A booked slot cannot be deleted",
                    exception.getMessage()
            );

            verify(timeSlotRepository, never())
                    .delete(any(TimeSlot.class));
        }

        @Test
        @DisplayName(
                "should reject another owner deleting slot"
        )
        void shouldRejectUnauthorizedSlotDelete() {

            Turf turf = createTurf();

            when(
                    turfRepository.findById(TURF_ID)
            ).thenReturn(Optional.of(turf));

            assertThrows(
                    AccessDeniedException.class,
                    () ->
                            turfService.deleteSlot(
                                    TURF_ID,
                                    SLOT_ID,
                                    OTHER_ACCOUNT_ID,
                                    OWNER_ROLE
                            )
            );

            verify(
                    timeSlotRepository,
                    never()
            ).findByIdAndTurf_Id(
                    any(),
                    any()
            );

            verify(timeSlotRepository, never())
                    .delete(any(TimeSlot.class));
        }
    }

    @Nested
    @DisplayName("Internal slot details")
    class InternalSlotDetailsTests {

        @Test
        @DisplayName(
                "should return authoritative internal slot data"
        )
        void shouldReturnInternalSlotDetails() {

            TimeSlot slot = createTimeSlot();

            InternalSlotResponse expectedResponse =
                    createInternalSlotResponse(
                            SlotStatus.AVAILABLE
                    );

            when(
                    timeSlotRepository.findById(
                            SLOT_ID
                    )
            ).thenReturn(Optional.of(slot));

            when(
                    turfMapper.toInternalSlotResponse(
                            slot
                    )
            ).thenReturn(expectedResponse);

            InternalSlotResponse response =
                    turfService
                            .getInternalSlotDetails(
                                    SLOT_ID
                            );

            assertSame(
                    expectedResponse,
                    response
            );

            assertEquals(
                    PRICE,
                    response.getPrice()
            );
        }

        @Test
        @DisplayName(
                "should throw when internal slot does not exist"
        )
        void shouldRejectMissingInternalSlot() {

            when(
                    timeSlotRepository.findById(
                            SLOT_ID
                    )
            ).thenReturn(Optional.empty());

            TimeSlotNotFoundException exception =
                    assertThrows(
                            TimeSlotNotFoundException.class,
                            () ->
                                    turfService
                                            .getInternalSlotDetails(
                                                    SLOT_ID
                                            )
                    );

            assertEquals(
                    "Slot not found with ID: "
                            + SLOT_ID,
                    exception.getMessage()
            );
        }
    }

    @Nested
    @DisplayName("Hold slot")
    class HoldSlotTests {

        @Test
        @DisplayName(
                "should atomically hold an available slot"
        )
        void shouldHoldSlotSuccessfully() {

            LocalDateTime expiry =
                    LocalDateTime.now()
                            .plusMinutes(2);

            SlotHoldRequest request =
                    SlotHoldRequest.builder()
                            .bookingId(BOOKING_ID)
                            .holdExpiresAt(expiry)
                            .build();

            TimeSlot heldSlot =
                    createTimeSlot();

            heldSlot.setStatus(SlotStatus.HELD);
            heldSlot.setHeldByBookingId(
                    BOOKING_ID.toString()
            );
            heldSlot.setHoldExpiresAt(expiry);

            InternalSlotResponse expectedResponse =
                    createInternalSlotResponse(
                            SlotStatus.HELD
                    );

            expectedResponse.setHeldByBookingId(
                    BOOKING_ID.toString()
            );

            expectedResponse.setHoldExpiresAt(
                    expiry
            );

            when(
                    timeSlotRepository.acquireSlot(
                            SLOT_ID,
                            BOOKING_ID.toString(),
                            expiry,
                            SlotStatus.AVAILABLE,
                            SlotStatus.HELD
                    )
            ).thenReturn(1);

            when(
                    timeSlotRepository.findById(
                            SLOT_ID
                    )
            ).thenReturn(Optional.of(heldSlot));

            when(
                    turfMapper.toInternalSlotResponse(
                            heldSlot
                    )
            ).thenReturn(expectedResponse);

            InternalSlotResponse response =
                    turfService.holdSlot(
                            SLOT_ID,
                            request
                    );

            assertSame(
                    expectedResponse,
                    response
            );

            assertEquals(
                    SlotStatus.HELD,
                    response.getStatus()
            );

            assertEquals(
                    BOOKING_ID.toString(),
                    response.getHeldByBookingId()
            );

            verify(
                    timeSlotRepository
            ).acquireSlot(
                    SLOT_ID,
                    BOOKING_ID.toString(),
                    expiry,
                    SlotStatus.AVAILABLE,
                    SlotStatus.HELD
            );
        }

        @Test
        @DisplayName(
                "should reject hold with expired time"
        )
        void shouldRejectPastHoldExpiry() {

            SlotHoldRequest request =
                    SlotHoldRequest.builder()
                            .bookingId(BOOKING_ID)
                            .holdExpiresAt(
                                    LocalDateTime.now()
                                            .minusSeconds(1)
                            )
                            .build();

            SlotAcquisitionException exception =
                    assertThrows(
                            SlotAcquisitionException.class,
                            () ->
                                    turfService.holdSlot(
                                            SLOT_ID,
                                            request
                                    )
                    );

            assertEquals(
                    "Hold expiry time must be in the future",
                    exception.getMessage()
            );

            verify(
                    timeSlotRepository,
                    never()
            ).acquireSlot(
                    any(),
                    any(),
                    any(),
                    any(),
                    any()
            );
        }

        @Test
        @DisplayName(
                "should reject hold when conditional update changes no rows"
        )
        void shouldRejectUnavailableSlotHold() {

            LocalDateTime expiry =
                    LocalDateTime.now()
                            .plusMinutes(2);

            SlotHoldRequest request =
                    SlotHoldRequest.builder()
                            .bookingId(BOOKING_ID)
                            .holdExpiresAt(expiry)
                            .build();

            when(
                    timeSlotRepository.acquireSlot(
                            SLOT_ID,
                            BOOKING_ID.toString(),
                            expiry,
                            SlotStatus.AVAILABLE,
                            SlotStatus.HELD
                    )
            ).thenReturn(0);

            SlotAcquisitionException exception =
                    assertThrows(
                            SlotAcquisitionException.class,
                            () ->
                                    turfService.holdSlot(
                                            SLOT_ID,
                                            request
                                    )
                    );

            assertEquals(
                    "Slot is unavailable, already held, booked, or does not exist",
                    exception.getMessage()
            );

            verify(
                    timeSlotRepository,
                    never()
            ).findById(any());
        }
    }

    @Nested
    @DisplayName("Confirm slot")
    class ConfirmSlotTests {

        @Test
        @DisplayName(
                "should confirm slot held by matching booking"
        )
        void shouldConfirmSlotSuccessfully() {

            SlotConfirmationRequest request =
                    SlotConfirmationRequest.builder()
                            .bookingId(BOOKING_ID)
                            .build();

            TimeSlot bookedSlot =
                    createTimeSlot();

            bookedSlot.setStatus(
                    SlotStatus.BOOKED
            );

            bookedSlot.setHeldByBookingId(
                    BOOKING_ID.toString()
            );

            InternalSlotResponse expectedResponse =
                    createInternalSlotResponse(
                            SlotStatus.BOOKED
                    );

            when(
                    timeSlotRepository.confirmSlot(
                            SLOT_ID,
                            BOOKING_ID.toString(),
                            SlotStatus.HELD,
                            SlotStatus.BOOKED
                    )
            ).thenReturn(1);

            when(
                    timeSlotRepository.findById(
                            SLOT_ID
                    )
            ).thenReturn(Optional.of(bookedSlot));

            when(
                    turfMapper.toInternalSlotResponse(
                            bookedSlot
                    )
            ).thenReturn(expectedResponse);

            InternalSlotResponse response =
                    turfService.confirmSlot(
                            SLOT_ID,
                            request
                    );

            assertEquals(
                    SlotStatus.BOOKED,
                    response.getStatus()
            );

            verify(
                    timeSlotRepository
            ).confirmSlot(
                    SLOT_ID,
                    BOOKING_ID.toString(),
                    SlotStatus.HELD,
                    SlotStatus.BOOKED
            );
        }

        @Test
        @DisplayName(
                "should reject confirmation by wrong booking"
        )
        void shouldRejectConfirmationConflict() {

            SlotConfirmationRequest request =
                    SlotConfirmationRequest.builder()
                            .bookingId(BOOKING_ID)
                            .build();

            when(
                    timeSlotRepository.confirmSlot(
                            SLOT_ID,
                            BOOKING_ID.toString(),
                            SlotStatus.HELD,
                            SlotStatus.BOOKED
                    )
            ).thenReturn(0);

            SlotStateConflictException exception =
                    assertThrows(
                            SlotStateConflictException.class,
                            () ->
                                    turfService.confirmSlot(
                                            SLOT_ID,
                                            request
                                    )
                    );

            assertEquals(
                    "Slot cannot be confirmed because it is not held by this booking",
                    exception.getMessage()
            );

            verify(
                    timeSlotRepository,
                    never()
            ).findById(any());
        }
    }

    @Nested
    @DisplayName("Release slot")
    class ReleaseSlotTests {

        @Test
        @DisplayName(
                "should release slot held by matching booking"
        )
        void shouldReleaseSlotSuccessfully() {

            SlotReleaseRequest request =
                    SlotReleaseRequest.builder()
                            .bookingId(BOOKING_ID)
                            .build();

            TimeSlot releasedSlot =
                    createTimeSlot();

            releasedSlot.setStatus(
                    SlotStatus.AVAILABLE
            );

            releasedSlot.setHeldByBookingId(null);
            releasedSlot.setHoldExpiresAt(null);

            InternalSlotResponse expectedResponse =
                    createInternalSlotResponse(
                            SlotStatus.AVAILABLE
                    );

            when(
                    timeSlotRepository.releaseSlot(
                            SLOT_ID,
                            BOOKING_ID.toString(),
                            SlotStatus.HELD,
                            SlotStatus.AVAILABLE
                    )
            ).thenReturn(1);

            when(
                    timeSlotRepository.findById(
                            SLOT_ID
                    )
            ).thenReturn(
                    Optional.of(releasedSlot)
            );

            when(
                    turfMapper.toInternalSlotResponse(
                            releasedSlot
                    )
            ).thenReturn(expectedResponse);

            InternalSlotResponse response =
                    turfService.releaseSlot(
                            SLOT_ID,
                            request
                    );

            assertEquals(
                    SlotStatus.AVAILABLE,
                    response.getStatus()
            );

            verify(
                    timeSlotRepository
            ).releaseSlot(
                    SLOT_ID,
                    BOOKING_ID.toString(),
                    SlotStatus.HELD,
                    SlotStatus.AVAILABLE
            );
        }

        @Test
        @DisplayName(
                "should reject release by wrong booking"
        )
        void shouldRejectReleaseConflict() {

            SlotReleaseRequest request =
                    SlotReleaseRequest.builder()
                            .bookingId(BOOKING_ID)
                            .build();

            when(
                    timeSlotRepository.releaseSlot(
                            SLOT_ID,
                            BOOKING_ID.toString(),
                            SlotStatus.HELD,
                            SlotStatus.AVAILABLE
                    )
            ).thenReturn(0);

            SlotStateConflictException exception =
                    assertThrows(
                            SlotStateConflictException.class,
                            () ->
                                    turfService.releaseSlot(
                                            SLOT_ID,
                                            request
                                    )
                    );

            assertEquals(
                    "Slot cannot be released because it is not held by this booking",
                    exception.getMessage()
            );

            verify(
                    timeSlotRepository,
                    never()
            ).findById(any());
        }
    }

    @Nested
    @DisplayName("Expired hold cleanup")
    class ReleaseExpiredHoldTests {

        @Test
        @DisplayName(
                "should return number of released expired holds"
        )
        void shouldReleaseExpiredHolds() {

            when(
                    timeSlotRepository
                            .releaseExpiredHolds(
                                    SlotStatus.HELD,
                                    SlotStatus.AVAILABLE
                            )
            ).thenReturn(3);

            int releasedCount =
                    turfService.releaseExpiredHolds();

            assertEquals(3, releasedCount);

            verify(
                    timeSlotRepository
            ).releaseExpiredHolds(
                    SlotStatus.HELD,
                    SlotStatus.AVAILABLE
            );
        }

        @Test
        @DisplayName(
                "should return zero when no holds expired"
        )
        void shouldReturnZeroWhenNoExpiredHolds() {

            when(
                    timeSlotRepository
                            .releaseExpiredHolds(
                                    SlotStatus.HELD,
                                    SlotStatus.AVAILABLE
                            )
            ).thenReturn(0);

            assertEquals(
                    0,
                    turfService.releaseExpiredHolds()
            );
        }
    }

    private TurfRequest createTurfRequest() {

        return TurfRequest.builder()
                .name("Bruno Sports Arena")
                .location("Velachery, Chennai")
                .build();
    }

    private Turf createTurf() {

        return Turf.builder()
                .id(TURF_ID)
                .name("Bruno Sports Arena")
                .location("Velachery, Chennai")
                .ownerId(OWNER_ACCOUNT_ID)
                .build();
    }

    private TurfResponse createTurfResponse() {

        return TurfResponse.builder()
                .turfId(TURF_ID)
                .name("Bruno Sports Arena")
                .location("Velachery, Chennai")
                .ownerId(OWNER_ACCOUNT_ID)
                .build();
    }

    private TimeSlotRequest createTimeSlotRequest() {

        return TimeSlotRequest.builder()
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
                .price(PRICE)
                .build();
    }

    private TimeSlot createTimeSlot() {

        return TimeSlot.builder()
                .id(SLOT_ID)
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
                .status(SlotStatus.AVAILABLE)
                .price(PRICE)
                .heldByBookingId(null)
                .holdExpiresAt(null)
                .turf(createTurf())
                .build();
    }

    private TimeSlotResponse
            createTimeSlotResponse(
                    SlotStatus status) {

        return TimeSlotResponse.builder()
                .slotId(SLOT_ID)
                .turfId(TURF_ID)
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
                .price(PRICE)
                .status(status)
                .build();
    }

    private InternalSlotResponse
            createInternalSlotResponse(
                    SlotStatus status) {

        return InternalSlotResponse.builder()
                .slotId(SLOT_ID)
                .turfId(TURF_ID)
                .price(PRICE)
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
                .status(status)
                .heldByBookingId(null)
                .holdExpiresAt(null)
                .build();
    }

    private void configureSlotLookup(
            SlotStatus status) {

        Turf turf = createTurf();

        TimeSlot slot = createTimeSlot();

        slot.setStatus(status);

        when(
                turfRepository.findById(TURF_ID)
        ).thenReturn(Optional.of(turf));

        when(
                timeSlotRepository
                        .findByIdAndTurf_Id(
                                SLOT_ID,
                                TURF_ID
                        )
        ).thenReturn(Optional.of(slot));
    }
}
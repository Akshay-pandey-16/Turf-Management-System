package com.turf_management.booking_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.turf_management.booking_service.client.CustomerClient;
import com.turf_management.booking_service.client.PaymentClient;
import com.turf_management.booking_service.client.TurfClient;
import com.turf_management.booking_service.config.BookingProperties;
import com.turf_management.booking_service.dto.BookingInitiationResponse;
import com.turf_management.booking_service.dto.BookingResponse;
import com.turf_management.booking_service.dto.CreateBookingRequest;
import com.turf_management.booking_service.dto.internal.BookingPaymentResultRequest;
import com.turf_management.booking_service.dto.internal.CustomerLookupResponse;
import com.turf_management.booking_service.dto.internal.SlotConfirmationRequest;
import com.turf_management.booking_service.dto.internal.SlotHoldRequest;
import com.turf_management.booking_service.dto.internal.SlotReleaseRequest;
import com.turf_management.booking_service.dto.internal.TurfSlotResponse;
import com.turf_management.booking_service.dto.payment.CreatePaymentRequest;
import com.turf_management.booking_service.dto.payment.PaymentCheckoutResponse;
import com.turf_management.booking_service.entity.Booking;
import com.turf_management.booking_service.entity.BookingStatus;
import com.turf_management.booking_service.exception.BookingCreationException;
import com.turf_management.booking_service.exception.BookingNotFoundException;
import com.turf_management.booking_service.exception.BookingStateException;
import com.turf_management.booking_service.repository.BookingRepository;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    private static final Long ACCOUNT_ID = 13L;
    private static final Long OTHER_ACCOUNT_ID = 99L;
    private static final Long CUSTOMER_ID = 7L;
    private static final Long TURF_ID = 1L;
    private static final Long SLOT_ID = 5L;

    private static final String BOOKING_ID =
            "550e8400-e29b-41d4-a716-446655440001";

    private static final String IDEMPOTENCY_KEY =
            "booking-unit-test-001";

    private static final String PAYMENT_ID =
            "550e8400-e29b-41d4-a716-446655440002";

    private static final String RAZORPAY_ORDER_ID =
            "order_test_001";

    private static final String RAZORPAY_PAYMENT_ID =
            "pay_test_001";

    private static final BigDecimal PRICE =
            new BigDecimal("1200.00");

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private CustomerClient customerClient;

    @Mock
    private TurfClient turfClient;

    @Mock
    private BookingProperties bookingProperties;

    @Mock
    private TransactionTemplate transactionTemplate;

    @Mock
    private PaymentClient paymentClient;

    @Mock
    private TransactionStatus transactionStatus;

    private BookingServiceImpl bookingService;

    @BeforeEach
    void setUp() {

        /*
         * Constructor order matches the final fields declared
         * in BookingServiceImpl.
         */
        bookingService = new BookingServiceImpl(
                bookingRepository,
                customerClient,
                turfClient,
                bookingProperties,
                transactionTemplate,
                paymentClient
        );
    }

    @Nested
    @DisplayName("Create booking")
    class CreateBookingTests {

        @Test
        @DisplayName(
                "should hold slot, save pending booking and create payment order"
        )
        void shouldCreateBookingSuccessfully() {

            enableTransactionExecution();

            CreateBookingRequest request =
                    createBookingRequest();

            CustomerLookupResponse customer =
                    createCustomerResponse();

            TurfSlotResponse slot =
                    createAvailableSlot();

            PaymentCheckoutResponse payment =
                    createPaymentResponse(
                            BOOKING_ID
                    );

            when(
                    bookingRepository
                            .findByIdempotencyKey(
                                    IDEMPOTENCY_KEY
                            )
            ).thenReturn(Optional.empty());

            when(
                    customerClient
                            .getCustomerByAccountId(
                                    ACCOUNT_ID
                            )
            ).thenReturn(customer);

            when(
                    turfClient
                            .getSlotDetails(SLOT_ID)
            ).thenReturn(slot);

            when(
                    bookingProperties
                            .getDurationSeconds()
            ).thenReturn(120L);

            when(
                    bookingRepository.saveAndFlush(
                            any(Booking.class)
                    )
            ).thenAnswer(invocation ->
                    invocation.getArgument(0)
            );

            when(
                    paymentClient.createPaymentOrder(
                            any(CreatePaymentRequest.class)
                    )
            ).thenReturn(payment);

            BookingInitiationResponse response =
                    bookingService.createBooking(
                            ACCOUNT_ID,
                            IDEMPOTENCY_KEY,
                            request
                    );

            assertNotNull(response);
            assertNotNull(response.getBooking());
            assertNotNull(response.getPayment());

            assertEquals(
                    BookingStatus.PENDING_PAYMENT,
                    response.getBooking().getStatus()
            );

            assertEquals(
                    ACCOUNT_ID,
                    captureSavedBooking()
                            .getAccountId()
            );

            assertEquals(
                    PRICE,
                    response.getBooking().getPrice()
            );

            assertEquals(
                    "PENDING",
                    response.getPayment().getStatus()
            );

            verify(customerClient)
                    .getCustomerByAccountId(
                            ACCOUNT_ID
                    );

            verify(turfClient)
                    .getSlotDetails(SLOT_ID);

            verify(turfClient)
                    .holdSlot(
                            eq(SLOT_ID),
                            any(SlotHoldRequest.class)
                    );

            verify(paymentClient)
                    .createPaymentOrder(
                            any(CreatePaymentRequest.class)
                    );
        }

        @Test
        @DisplayName(
                "should save authoritative Turf Service price and IDs"
        )
        void shouldUseAuthoritativeSlotData() {

            enableTransactionExecution();
            configureSuccessfulNewBooking();

            bookingService.createBooking(
                    ACCOUNT_ID,
                    IDEMPOTENCY_KEY,
                    createBookingRequest()
            );

            ArgumentCaptor<Booking> bookingCaptor =
                    ArgumentCaptor.forClass(
                            Booking.class
                    );

            verify(bookingRepository)
                    .saveAndFlush(
                            bookingCaptor.capture()
                    );

            Booking savedBooking =
                    bookingCaptor.getValue();

            assertNotNull(
                    savedBooking.getBookingId()
            );

            assertEquals(
                    36,
                    savedBooking
                            .getBookingId()
                            .length()
            );

            assertEquals(
                    ACCOUNT_ID,
                    savedBooking.getAccountId()
            );

            assertEquals(
                    CUSTOMER_ID,
                    savedBooking.getCustomerId()
            );

            assertEquals(
                    TURF_ID,
                    savedBooking.getTurfId()
            );

            assertEquals(
                    SLOT_ID,
                    savedBooking.getSlotId()
            );

            assertEquals(
                    PRICE,
                    savedBooking.getPrice()
            );

            assertEquals(
                    BookingStatus.PENDING_PAYMENT,
                    savedBooking.getStatus()
            );

            assertEquals(
                    IDEMPOTENCY_KEY,
                    savedBooking.getIdempotencyKey()
            );

            assertNotNull(
                    savedBooking.getCreatedAt()
            );

            assertNotNull(
                    savedBooking.getUpdatedAt()
            );

            assertNotNull(
                    savedBooking.getHoldExpiresAt()
            );

            assertTrue(
                    savedBooking
                            .getHoldExpiresAt()
                            .isAfter(
                                    savedBooking.getCreatedAt()
                            )
            );
        }

        @Test
        @DisplayName(
                "should send generated booking and customer data to Payment Service"
        )
        void shouldCreateCorrectPaymentRequest() {

            enableTransactionExecution();
            configureSuccessfulNewBooking();

            bookingService.createBooking(
                    ACCOUNT_ID,
                    IDEMPOTENCY_KEY,
                    createBookingRequest()
            );

            ArgumentCaptor<CreatePaymentRequest>
                    paymentRequestCaptor =
                    ArgumentCaptor.forClass(
                            CreatePaymentRequest.class
                    );

            verify(paymentClient)
                    .createPaymentOrder(
                            paymentRequestCaptor.capture()
                    );

            CreatePaymentRequest paymentRequest =
                    paymentRequestCaptor.getValue();

            assertNotNull(
                    paymentRequest.getBookingId()
            );

            assertEquals(
                    ACCOUNT_ID,
                    paymentRequest.getAccountId()
            );

            assertEquals(
                    PRICE,
                    paymentRequest.getAmount()
            );

            assertEquals(
                    "Test Customer",
                    paymentRequest.getCustomerName()
            );

            assertEquals(
                    "customer.test@example.com",
                    paymentRequest.getCustomerEmail()
            );

            assertEquals(
                    "9876543210",
                    paymentRequest.getCustomerContact()
            );
        }

        @Test
        @DisplayName(
                "should pass generated booking UUID and expiry to Turf Service"
        )
        void shouldCreateCorrectSlotHoldRequest() {

            enableTransactionExecution();
            configureSuccessfulNewBooking();

            bookingService.createBooking(
                    ACCOUNT_ID,
                    IDEMPOTENCY_KEY,
                    createBookingRequest()
            );

            ArgumentCaptor<SlotHoldRequest>
                    holdRequestCaptor =
                    ArgumentCaptor.forClass(
                            SlotHoldRequest.class
                    );

            verify(turfClient)
                    .holdSlot(
                            eq(SLOT_ID),
                            holdRequestCaptor.capture()
                    );

            SlotHoldRequest holdRequest =
                    holdRequestCaptor.getValue();

            assertNotNull(
                    holdRequest.getBookingId()
            );

            assertNotNull(
                    holdRequest.getHoldExpiresAt()
            );

            assertTrue(
                    holdRequest
                            .getHoldExpiresAt()
                            .isAfter(
                                    LocalDateTime.now()
                                            .plusSeconds(100)
                            )
            );
        }

        @Test
        @DisplayName(
                "should reject unavailable slot without holding or saving it"
        )
        void shouldRejectUnavailableSlot() {

            TurfSlotResponse slot =
                    createAvailableSlot();

            slot.setStatus("BOOKED");

            when(
                    bookingRepository
                            .findByIdempotencyKey(
                                    IDEMPOTENCY_KEY
                            )
            ).thenReturn(Optional.empty());

            when(
                    customerClient
                            .getCustomerByAccountId(
                                    ACCOUNT_ID
                            )
            ).thenReturn(
                    createCustomerResponse()
            );

            when(
                    turfClient.getSlotDetails(
                            SLOT_ID
                    )
            ).thenReturn(slot);

            BookingStateException exception =
                    assertThrows(
                            BookingStateException.class,
                            () ->
                                    bookingService
                                            .createBooking(
                                                    ACCOUNT_ID,
                                                    IDEMPOTENCY_KEY,
                                                    createBookingRequest()
                                            )
                    );

            assertEquals(
                    "Selected slot is not available",
                    exception.getMessage()
            );

            verify(turfClient, never())
                    .holdSlot(
                            any(),
                            any(SlotHoldRequest.class)
                    );

            verify(bookingRepository, never())
                    .saveAndFlush(
                            any(Booking.class)
                    );

            verify(paymentClient, never())
                    .createPaymentOrder(
                            any(CreatePaymentRequest.class)
                    );
        }

        @Test
        @DisplayName(
                "should release Turf slot when Payment Service fails"
        )
        void shouldReleaseSlotWhenPaymentServiceFails() {

            enableTransactionExecution();

            when(
                    bookingRepository
                            .findByIdempotencyKey(
                                    IDEMPOTENCY_KEY
                            )
            ).thenReturn(Optional.empty());

            when(
                    customerClient
                            .getCustomerByAccountId(
                                    ACCOUNT_ID
                            )
            ).thenReturn(
                    createCustomerResponse()
            );

            when(
                    turfClient.getSlotDetails(
                            SLOT_ID
                    )
            ).thenReturn(
                    createAvailableSlot()
            );

            when(
                    bookingProperties
                            .getDurationSeconds()
            ).thenReturn(120L);

            when(
                    bookingRepository.saveAndFlush(
                            any(Booking.class)
                    )
            ).thenAnswer(invocation ->
                    invocation.getArgument(0)
            );

            when(
                    paymentClient.createPaymentOrder(
                            any(CreatePaymentRequest.class)
                    )
            ).thenThrow(
                    new RuntimeException(
                            "Payment Service unavailable"
                    )
            );

            BookingCreationException exception =
                    assertThrows(
                            BookingCreationException.class,
                            () ->
                                    bookingService
                                            .createBooking(
                                                    ACCOUNT_ID,
                                                    IDEMPOTENCY_KEY,
                                                    createBookingRequest()
                                            )
                    );

            assertEquals(
                    "Booking could not be created",
                    exception.getMessage()
            );

            ArgumentCaptor<SlotReleaseRequest>
                    releaseCaptor =
                    ArgumentCaptor.forClass(
                            SlotReleaseRequest.class
                    );

            verify(turfClient)
                    .releaseSlot(
                            eq(SLOT_ID),
                            releaseCaptor.capture()
                    );

            assertNotNull(
                    releaseCaptor
                            .getValue()
                            .getBookingId()
            );
        }

        @Test
        @DisplayName(
                "should release slot when transaction returns null"
        )
        void shouldReleaseSlotWhenBookingSaveReturnsNull() {

            when(
                    bookingRepository
                            .findByIdempotencyKey(
                                    IDEMPOTENCY_KEY
                            )
            ).thenReturn(Optional.empty());

            when(
                    customerClient
                            .getCustomerByAccountId(
                                    ACCOUNT_ID
                            )
            ).thenReturn(
                    createCustomerResponse()
            );

            when(
                    turfClient.getSlotDetails(
                            SLOT_ID
                    )
            ).thenReturn(
                    createAvailableSlot()
            );

            when(
                    bookingProperties
                            .getDurationSeconds()
            ).thenReturn(120L);

            when(
                    transactionTemplate.execute(
                            any(TransactionCallback.class)
                    )
            ).thenReturn(null);

            BookingCreationException exception =
                    assertThrows(
                            BookingCreationException.class,
                            () ->
                                    bookingService
                                            .createBooking(
                                                    ACCOUNT_ID,
                                                    IDEMPOTENCY_KEY,
                                                    createBookingRequest()
                                            )
                    );

            assertEquals(
                    "Booking could not be created",
                    exception.getMessage()
            );

            verify(turfClient)
                    .releaseSlot(
                            eq(SLOT_ID),
                            any(SlotReleaseRequest.class)
                    );

            verify(paymentClient, never())
                    .createPaymentOrder(
                            any(CreatePaymentRequest.class)
                    );
        }
    }

    @Nested
    @DisplayName("Idempotent booking creation")
    class IdempotencyTests {

        @Test
        @DisplayName(
                "should return checkout for existing pending booking"
        )
        void shouldReturnExistingPendingBooking() {

            Booking existingBooking =
                    createBooking(
                            BookingStatus.PENDING_PAYMENT
                    );

            when(
                    bookingRepository
                            .findByIdempotencyKey(
                                    IDEMPOTENCY_KEY
                            )
            ).thenReturn(
                    Optional.of(existingBooking)
            );

            when(
                    customerClient
                            .getCustomerByAccountId(
                                    ACCOUNT_ID
                            )
            ).thenReturn(
                    createCustomerResponse()
            );

            when(
                    paymentClient.createPaymentOrder(
                            any(CreatePaymentRequest.class)
                    )
            ).thenReturn(
                    createPaymentResponse(
                            BOOKING_ID
                    )
            );

            BookingInitiationResponse response =
                    bookingService.createBooking(
                            ACCOUNT_ID,
                            IDEMPOTENCY_KEY,
                            createBookingRequest()
                    );

            assertNotNull(response);

            assertEquals(
                    BOOKING_ID,
                    response
                            .getBooking()
                            .getBookingId()
            );

            assertEquals(
                    BookingStatus.PENDING_PAYMENT,
                    response
                            .getBooking()
                            .getStatus()
            );

            verify(turfClient, never())
                    .getSlotDetails(any());

            verify(turfClient, never())
                    .holdSlot(
                            any(),
                            any(SlotHoldRequest.class)
                    );

            verify(bookingRepository, never())
                    .saveAndFlush(
                            any(Booking.class)
                    );

            verify(paymentClient)
                    .createPaymentOrder(
                            any(CreatePaymentRequest.class)
                    );
        }

        @Test
        @DisplayName(
                "should reject existing expired booking"
        )
        void shouldRejectExistingExpiredBooking() {

            Booking existingBooking =
                    createBooking(
                            BookingStatus.EXPIRED
                    );

            when(
                    bookingRepository
                            .findByIdempotencyKey(
                                    IDEMPOTENCY_KEY
                            )
            ).thenReturn(
                    Optional.of(existingBooking)
            );

            when(
                    customerClient
                            .getCustomerByAccountId(
                                    ACCOUNT_ID
                            )
            ).thenReturn(
                    createCustomerResponse()
            );

            BookingStateException exception =
                    assertThrows(
                            BookingStateException.class,
                            () ->
                                    bookingService
                                            .createBooking(
                                                    ACCOUNT_ID,
                                                    IDEMPOTENCY_KEY,
                                                    createBookingRequest()
                                            )
                    );

            assertEquals(
                    "Payment can be initiated only for a pending-payment booking",
                    exception.getMessage()
            );

            verify(paymentClient, never())
                    .createPaymentOrder(
                            any(CreatePaymentRequest.class)
                    );

            verify(turfClient, never())
                    .holdSlot(
                            any(),
                            any(SlotHoldRequest.class)
                    );
        }

        @Test
        @DisplayName(
                "should reject existing booking owned by another account"
        )
        void shouldRejectAnotherAccountsIdempotencyKey() {

            Booking existingBooking =
                    createBooking(
                            BookingStatus.PENDING_PAYMENT
                    );

            when(
                    bookingRepository
                            .findByIdempotencyKey(
                                    IDEMPOTENCY_KEY
                            )
            ).thenReturn(
                    Optional.of(existingBooking)
            );

            AccessDeniedException exception =
                    assertThrows(
                            AccessDeniedException.class,
                            () ->
                                    bookingService
                                            .createBooking(
                                                    OTHER_ACCOUNT_ID,
                                                    IDEMPOTENCY_KEY,
                                                    createBookingRequest()
                                            )
                    );

            assertEquals(
                    "You can access only your own bookings",
                    exception.getMessage()
            );

            verify(customerClient, never())
                    .getCustomerByAccountId(any());

            verify(paymentClient, never())
                    .createPaymentOrder(any());
        }
    }

    @Nested
    @DisplayName("Get bookings")
    class GetBookingTests {

        @Test
        @DisplayName(
                "should return booking to its owner"
        )
        void shouldReturnBookingToOwner() {

            Booking booking =
                    createBooking(
                            BookingStatus.PENDING_PAYMENT
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(Optional.of(booking));

            BookingResponse response =
                    bookingService.getBookingById(
                            BOOKING_ID,
                            ACCOUNT_ID,
                            "CUSTOMER"
                    );

            assertEquals(
                    BOOKING_ID,
                    response.getBookingId()
            );

            assertEquals(
                    BookingStatus.PENDING_PAYMENT,
                    response.getStatus()
            );
        }

        @Test
        @DisplayName(
                "should allow Admin to access another account booking"
        )
        void shouldAllowAdminAccess() {

            Booking booking =
                    createBooking(
                            BookingStatus.CONFIRMED
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(Optional.of(booking));

            BookingResponse response =
                    bookingService.getBookingById(
                            BOOKING_ID,
                            OTHER_ACCOUNT_ID,
                            "ADMIN"
                    );

            assertEquals(
                    BOOKING_ID,
                    response.getBookingId()
            );

            assertEquals(
                    BookingStatus.CONFIRMED,
                    response.getStatus()
            );
        }

        @Test
        @DisplayName(
                "should reject another customer accessing booking"
        )
        void shouldRejectAnotherCustomer() {

            Booking booking =
                    createBooking(
                            BookingStatus.PENDING_PAYMENT
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(Optional.of(booking));

            assertThrows(
                    AccessDeniedException.class,
                    () ->
                            bookingService
                                    .getBookingById(
                                            BOOKING_ID,
                                            OTHER_ACCOUNT_ID,
                                            "CUSTOMER"
                                    )
            );
        }

        @Test
        @DisplayName(
                "should throw when booking is not found"
        )
        void shouldThrowWhenBookingNotFound() {

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(Optional.empty());

            BookingNotFoundException exception =
                    assertThrows(
                            BookingNotFoundException.class,
                            () ->
                                    bookingService
                                            .getBookingById(
                                                    BOOKING_ID,
                                                    ACCOUNT_ID,
                                                    "CUSTOMER"
                                            )
                    );

            assertEquals(
                    "Booking not found with ID: "
                            + BOOKING_ID,
                    exception.getMessage()
            );
        }

        @Test
        @DisplayName(
                "should return authenticated account bookings"
        )
        void shouldReturnMyBookings() {

            Booking first =
                    createBooking(
                            BookingStatus.PENDING_PAYMENT
                    );

            Booking second =
                    createBooking(
                            BookingStatus.CONFIRMED
                    );

            second.setBookingId(
                    "550e8400-e29b-41d4-a716-446655440099"
            );

            when(
                    bookingRepository
                            .findByAccountIdOrderByCreatedAtDesc(
                                    ACCOUNT_ID
                            )
            ).thenReturn(
                    List.of(first, second)
            );

            List<BookingResponse> responses =
                    bookingService.getMyBookings(
                            ACCOUNT_ID
                    );

            assertEquals(
                    2,
                    responses.size()
            );

            assertEquals(
                    BookingStatus.PENDING_PAYMENT,
                    responses.get(0).getStatus()
            );

            assertEquals(
                    BookingStatus.CONFIRMED,
                    responses.get(1).getStatus()
            );
        }
    }

    @Nested
    @DisplayName("Cancel booking")
    class CancelBookingTests {

        @Test
        @DisplayName(
                "should release slot and cancel pending booking"
        )
        void shouldCancelPendingBooking() {

            enableTransactionExecution();

            Booking booking =
                    createBooking(
                            BookingStatus.PENDING_PAYMENT
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(booking)
            );

            when(
                    bookingRepository.saveAndFlush(
                            any(Booking.class)
                    )
            ).thenAnswer(invocation ->
                    invocation.getArgument(0)
            );

            BookingResponse response =
                    bookingService.cancelBooking(
                            BOOKING_ID,
                            ACCOUNT_ID,
                            "CUSTOMER"
                    );

            assertEquals(
                    BookingStatus.CANCELLED,
                    response.getStatus()
            );

            assertNotNull(
                    response.getCancelledAt()
            );

            ArgumentCaptor<SlotReleaseRequest>
                    releaseCaptor =
                    ArgumentCaptor.forClass(
                            SlotReleaseRequest.class
                    );

            verify(turfClient)
                    .releaseSlot(
                            eq(SLOT_ID),
                            releaseCaptor.capture()
                    );

            assertEquals(
                    UUID.fromString(BOOKING_ID),
                    releaseCaptor
                            .getValue()
                            .getBookingId()
            );

            verify(bookingRepository)
                    .saveAndFlush(booking);
        }

        @Test
        @DisplayName(
                "should reject cancellation of confirmed booking"
        )
        void shouldRejectConfirmedBookingCancellation() {

            Booking booking =
                    createBooking(
                            BookingStatus.CONFIRMED
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(booking)
            );

            BookingStateException exception =
                    assertThrows(
                            BookingStateException.class,
                            () ->
                                    bookingService
                                            .cancelBooking(
                                                    BOOKING_ID,
                                                    ACCOUNT_ID,
                                                    "CUSTOMER"
                                            )
                    );

            assertEquals(
                    "Only a pending-payment booking can be cancelled",
                    exception.getMessage()
            );

            verify(turfClient, never())
                    .releaseSlot(
                            any(),
                            any(SlotReleaseRequest.class)
                    );
        }

        @Test
        @DisplayName(
                "should reject cancellation by another customer"
        )
        void shouldRejectCancellationByAnotherCustomer() {

            Booking booking =
                    createBooking(
                            BookingStatus.PENDING_PAYMENT
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(booking)
            );

            assertThrows(
                    AccessDeniedException.class,
                    () ->
                            bookingService
                                    .cancelBooking(
                                            BOOKING_ID,
                                            OTHER_ACCOUNT_ID,
                                            "CUSTOMER"
                                    )
            );

            verify(turfClient, never())
                    .releaseSlot(
                            any(),
                            any(SlotReleaseRequest.class)
                    );
        }
    }

    @Nested
    @DisplayName("Payment success")
    class PaymentSuccessTests {

        @Test
        @DisplayName(
                "should confirm Turf slot and booking after successful payment"
        )
        void shouldConfirmBookingPayment() {

            enableTransactionExecution();

            Booking booking =
                    createBooking(
                            BookingStatus.PENDING_PAYMENT
                    );

            booking.setHoldExpiresAt(
                    LocalDateTime.now()
                            .plusMinutes(2)
            );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(booking)
            );

            when(
                    bookingRepository.saveAndFlush(
                            any(Booking.class)
                    )
            ).thenAnswer(invocation ->
                    invocation.getArgument(0)
            );

            BookingResponse response =
                    bookingService
                            .confirmBookingPayment(
                                    BOOKING_ID,
                                    createPaymentResultRequest()
                            );

            assertEquals(
                    BookingStatus.CONFIRMED,
                    response.getStatus()
            );

            assertNotNull(
                    response.getConfirmedAt()
            );

            assertEquals(
                    PAYMENT_ID,
                    booking.getPaymentReference()
            );

            ArgumentCaptor<SlotConfirmationRequest>
                    confirmationCaptor =
                    ArgumentCaptor.forClass(
                            SlotConfirmationRequest.class
                    );

            verify(turfClient)
                    .confirmSlot(
                            eq(SLOT_ID),
                            confirmationCaptor.capture()
                    );

            assertEquals(
                    UUID.fromString(BOOKING_ID),
                    confirmationCaptor
                            .getValue()
                            .getBookingId()
            );

            verify(bookingRepository)
                    .saveAndFlush(booking);
        }

        @Test
        @DisplayName(
                "should return immediately when booking is already confirmed"
        )
        void shouldHandleRepeatedSuccessCallback() {

            Booking booking =
                    createBooking(
                            BookingStatus.CONFIRMED
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(booking)
            );

            BookingResponse response =
                    bookingService
                            .confirmBookingPayment(
                                    BOOKING_ID,
                                    createPaymentResultRequest()
                            );

            assertEquals(
                    BookingStatus.CONFIRMED,
                    response.getStatus()
            );

            verify(turfClient, never())
                    .confirmSlot(
                            any(),
                            any(SlotConfirmationRequest.class)
                    );

            verify(bookingRepository, never())
                    .saveAndFlush(any());
        }

        @Test
        @DisplayName(
                "should reject successful payment when hold has expired"
        )
        void shouldRejectExpiredHold() {

            Booking booking =
                    createBooking(
                            BookingStatus.PENDING_PAYMENT
                    );

            booking.setHoldExpiresAt(
                    LocalDateTime.now()
                            .minusSeconds(1)
            );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(booking)
            );

            BookingStateException exception =
                    assertThrows(
                            BookingStateException.class,
                            () ->
                                    bookingService
                                            .confirmBookingPayment(
                                                    BOOKING_ID,
                                                    createPaymentResultRequest()
                                            )
                    );

            assertEquals(
                    "Booking hold has expired",
                    exception.getMessage()
            );

            verify(turfClient, never())
                    .confirmSlot(
                            any(),
                            any(SlotConfirmationRequest.class)
                    );
        }

        @Test
        @DisplayName(
                "should reject confirmation from cancelled status"
        )
        void shouldRejectInvalidConfirmationState() {

            Booking booking =
                    createBooking(
                            BookingStatus.CANCELLED
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(booking)
            );

            BookingStateException exception =
                    assertThrows(
                            BookingStateException.class,
                            () ->
                                    bookingService
                                            .confirmBookingPayment(
                                                    BOOKING_ID,
                                                    createPaymentResultRequest()
                                            )
                    );

            assertEquals(
                    "Booking cannot be confirmed from status: CANCELLED",
                    exception.getMessage()
            );
        }
    }

    @Nested
    @DisplayName("Payment failure")
    class PaymentFailureTests {

        @Test
        @DisplayName(
                "should release slot and mark booking payment failed"
        )
        void shouldFailBookingPayment() {

            enableTransactionExecution();

            Booking booking =
                    createBooking(
                            BookingStatus.PENDING_PAYMENT
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(booking)
            );

            when(
                    bookingRepository.saveAndFlush(
                            any(Booking.class)
                    )
            ).thenAnswer(invocation ->
                    invocation.getArgument(0)
            );

            BookingResponse response =
                    bookingService.failBookingPayment(
                            BOOKING_ID,
                            createPaymentResultRequest()
                    );

            assertEquals(
                    BookingStatus.PAYMENT_FAILED,
                    response.getStatus()
            );

            assertEquals(
                    PAYMENT_ID,
                    booking.getPaymentReference()
            );

            verify(turfClient)
                    .releaseSlot(
                            eq(SLOT_ID),
                            any(SlotReleaseRequest.class)
                    );

            verify(bookingRepository)
                    .saveAndFlush(booking);
        }

        @Test
        @DisplayName(
                "should return immediately when booking is already payment failed"
        )
        void shouldHandleRepeatedFailureCallback() {

            Booking booking =
                    createBooking(
                            BookingStatus.PAYMENT_FAILED
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(booking)
            );

            BookingResponse response =
                    bookingService.failBookingPayment(
                            BOOKING_ID,
                            createPaymentResultRequest()
                    );

            assertEquals(
                    BookingStatus.PAYMENT_FAILED,
                    response.getStatus()
            );

            verify(turfClient, never())
                    .releaseSlot(
                            any(),
                            any(SlotReleaseRequest.class)
                    );

            verify(bookingRepository, never())
                    .saveAndFlush(any());
        }

        @Test
        @DisplayName(
                "should reject payment failure from confirmed status"
        )
        void shouldRejectInvalidPaymentFailureState() {

            Booking booking =
                    createBooking(
                            BookingStatus.CONFIRMED
                    );

            when(
                    bookingRepository.findById(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(booking)
            );

            BookingStateException exception =
                    assertThrows(
                            BookingStateException.class,
                            () ->
                                    bookingService
                                            .failBookingPayment(
                                                    BOOKING_ID,
                                                    createPaymentResultRequest()
                                            )
                    );

            assertEquals(
                    "Booking cannot be failed from status: CONFIRMED",
                    exception.getMessage()
            );

            verify(turfClient, never())
                    .releaseSlot(
                            any(),
                            any(SlotReleaseRequest.class)
                    );
        }
    }

    private CreateBookingRequest createBookingRequest() {

        return CreateBookingRequest.builder()
                .slotId(SLOT_ID)
                .build();
    }

    private CustomerLookupResponse
            createCustomerResponse() {

        return CustomerLookupResponse.builder()
                .customerId(CUSTOMER_ID)
                .accountId(ACCOUNT_ID)
                .email(
                        "customer.test@example.com"
                )
                .fullName("Test Customer")
                .contactNumber("9876543210")
                .build();
    }

    private TurfSlotResponse createAvailableSlot() {

        return TurfSlotResponse.builder()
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
                .status("AVAILABLE")
                .heldByBookingId(null)
                .holdExpiresAt(null)
                .build();
    }

    private PaymentCheckoutResponse
            createPaymentResponse(
                    String bookingId) {

        return PaymentCheckoutResponse.builder()
                .paymentId(PAYMENT_ID)
                .bookingId(bookingId)
                .razorpayOrderId(
                        RAZORPAY_ORDER_ID
                )
                .razorpayKeyId(
                        "rzp_test_public_key"
                )
                .amount(PRICE)
                .amountSubunits(120000L)
                .currency("INR")
                .status("PENDING")
                .companyName(
                        "Turf Booking System"
                )
                .customerName("Test Customer")
                .customerEmail(
                        "customer.test@example.com"
                )
                .customerContact(
                        "9876543210"
                )
                .build();
    }

    private Booking createBooking(
            BookingStatus status) {

        LocalDateTime now =
                LocalDateTime.now();

        return Booking.builder()
                .bookingId(BOOKING_ID)
                .accountId(ACCOUNT_ID)
                .customerId(CUSTOMER_ID)
                .turfId(TURF_ID)
                .slotId(SLOT_ID)
                .price(PRICE)
                .status(status)
                .createdAt(now)
                .updatedAt(now)
                .holdExpiresAt(
                        now.plusMinutes(2)
                )
                .confirmedAt(
                        status == BookingStatus.CONFIRMED
                                ? now
                                : null
                )
                .cancelledAt(
                        status == BookingStatus.CANCELLED
                                ? now
                                : null
                )
                .paymentReference(null)
                .idempotencyKey(
                        IDEMPOTENCY_KEY
                )
                .build();
    }

    private BookingPaymentResultRequest
            createPaymentResultRequest() {

        return BookingPaymentResultRequest.builder()
                .paymentId(PAYMENT_ID)
                .razorpayOrderId(
                        RAZORPAY_ORDER_ID
                )
                .razorpayPaymentId(
                        RAZORPAY_PAYMENT_ID
                )
                .build();
    }

    private void configureSuccessfulNewBooking() {

        when(
                bookingRepository
                        .findByIdempotencyKey(
                                IDEMPOTENCY_KEY
                        )
        ).thenReturn(Optional.empty());

        when(
                customerClient
                        .getCustomerByAccountId(
                                ACCOUNT_ID
                        )
        ).thenReturn(
                createCustomerResponse()
        );

        when(
                turfClient.getSlotDetails(
                        SLOT_ID
                )
        ).thenReturn(
                createAvailableSlot()
        );

        when(
                bookingProperties
                        .getDurationSeconds()
        ).thenReturn(120L);

        when(
                bookingRepository.saveAndFlush(
                        any(Booking.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        when(
                paymentClient.createPaymentOrder(
                        any(CreatePaymentRequest.class)
                )
        ).thenAnswer(invocation -> {

            CreatePaymentRequest request =
                    invocation.getArgument(0);

            return createPaymentResponse(
                    request.getBookingId()
            );
        });
    }

    /**
     * Makes mocked TransactionTemplate execute transaction
     * callbacks immediately.
     */
    @SuppressWarnings({
            "rawtypes",
            "unchecked"
    })
    private void enableTransactionExecution() {

        when(
                transactionTemplate.execute(
                        any(TransactionCallback.class)
                )
        ).thenAnswer(invocation -> {

            TransactionCallback callback =
                    invocation.getArgument(0);

            return callback.doInTransaction(
                    transactionStatus
            );
        });
    }

    /**
     * Captures the Booking passed to saveAndFlush().
     *
     * Use only in a test where saveAndFlush is called exactly once.
     */
    private Booking captureSavedBooking() {

        ArgumentCaptor<Booking> bookingCaptor =
                ArgumentCaptor.forClass(
                        Booking.class
                );

        verify(bookingRepository)
                .saveAndFlush(
                        bookingCaptor.capture()
                );

        return bookingCaptor.getValue();
    }
}
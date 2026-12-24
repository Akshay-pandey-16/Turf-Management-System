package com.turf_management.payment_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.json.JSONObject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.razorpay.Order;
import com.razorpay.OrderClient;
import com.razorpay.PaymentClient;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import com.turf_management.payment_service.client.BookingClient;
import com.turf_management.payment_service.config.RazorpayProperties;
import com.turf_management.payment_service.dto.CreatePaymentRequest;
import com.turf_management.payment_service.dto.PaymentCheckoutResponse;
import com.turf_management.payment_service.dto.PaymentVerificationResponse;
import com.turf_management.payment_service.dto.VerifyPaymentRequest;
import com.turf_management.payment_service.dto.internal.BookingPaymentResultRequest;
import com.turf_management.payment_service.entity.Payment;
import com.turf_management.payment_service.entity.PaymentStatus;
import com.turf_management.payment_service.exception.PaymentGatewayException;
import com.turf_management.payment_service.exception.PaymentNotFoundException;
import com.turf_management.payment_service.exception.PaymentVerificationException;
import com.turf_management.payment_service.exception.WebhookVerificationException;
import com.turf_management.payment_service.repository.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    private static final String PAYMENT_ID =
            "550e8400-e29b-41d4-a716-446655440001";

    private static final String BOOKING_ID =
            "550e8400-e29b-41d4-a716-446655440002";

    private static final String RAZORPAY_ORDER_ID =
            "order_test_001";

    private static final String RAZORPAY_PAYMENT_ID =
            "pay_test_001";

    private static final String RAZORPAY_SIGNATURE =
            "test_signature";

    private static final String KEY_SECRET =
            "test-key-secret";

    private static final String WEBHOOK_SECRET =
            "test-webhook-secret";

    private static final Long ACCOUNT_ID = 13L;

    private static final Long OTHER_ACCOUNT_ID = 99L;

    private static final BigDecimal AMOUNT =
            new BigDecimal("1200.00");

    private static final long AMOUNT_SUBUNITS =
            120000L;

    private static final String CURRENCY = "INR";

    @Mock
    private PaymentRepository paymentRepository;

    /*
     * Do not use RETURNS_DEEP_STUBS here.
     *
     * RazorpayClient exposes orders and payments as fields,
     * not as getter-returned values. Therefore, the fields must
     * be assigned explicit mocks.
     */
    private RazorpayClient razorpayClient;

    @Mock
    private OrderClient razorpayOrderClient;

    /*
     * This is Razorpay SDK's PaymentClient, not the project's
     * BookingClient.
     */
    @Mock
    private PaymentClient razorpayPaymentClient;

    @Mock
    private RazorpayProperties razorpayProperties;

    @Mock
    private BookingClient bookingClient;

    private ObjectMapper objectMapper;

    @Mock
    private TransactionTemplate transactionTemplate;

    @Mock
    private TransactionStatus transactionStatus;

    private PaymentServiceImpl paymentService;

    @BeforeEach
    void setUp() {

        razorpayClient =
                mock(RazorpayClient.class);

        /*
         * Explicitly assign Razorpay's nested clients.
         * Without this, razorpayClient.orders and
         * razorpayClient.payments remain null.
         */
        razorpayClient.orders =
                razorpayOrderClient;

        razorpayClient.payments =
                razorpayPaymentClient;

        objectMapper =
                new ObjectMapper();

        paymentService =
                new PaymentServiceImpl(
                        paymentRepository,
                        razorpayClient,
                        razorpayProperties,
                        bookingClient,
                        objectMapper,
                        transactionTemplate
                );
    }

    @Nested
    @DisplayName("Create payment order")
    class CreatePaymentOrderTests {

        @Test
        @DisplayName(
                "should create Razorpay order and save pending payment"
        )
        void shouldCreatePaymentOrderSuccessfully()
                throws Exception {

            CreatePaymentRequest request =
                    createPaymentRequest();

            Order razorpayOrder =
                    mock(Order.class);

            when(
                    paymentRepository.findByBookingId(
                            BOOKING_ID
                    )
            ).thenReturn(Optional.empty());

            configureCheckoutProperties();

            when(
                    razorpayOrderClient.create(
                            any(JSONObject.class)
                    )
            ).thenReturn(razorpayOrder);

            when(
                    razorpayOrder.<String>get("id")
            ).thenReturn(RAZORPAY_ORDER_ID);

            when(
                    paymentRepository.save(
                            any(Payment.class)
                    )
            ).thenAnswer(invocation ->
                    invocation.getArgument(0)
            );

            PaymentCheckoutResponse response =
                    paymentService.createPaymentOrder(
                            request
                    );

            assertNotNull(response);
            assertNotNull(response.getPaymentId());

            assertEquals(
                    BOOKING_ID,
                    response.getBookingId()
            );

            assertEquals(
                    RAZORPAY_ORDER_ID,
                    response.getRazorpayOrderId()
            );

            assertEquals(
                    AMOUNT,
                    response.getAmount()
            );

            assertEquals(
                    AMOUNT_SUBUNITS,
                    response.getAmountSubunits()
            );

            assertEquals(
                    CURRENCY,
                    response.getCurrency()
            );

            assertEquals(
                    PaymentStatus.PENDING,
                    response.getStatus()
            );

            assertEquals(
                    "rzp_test_public_key",
                    response.getRazorpayKeyId()
            );

            assertEquals(
                    "Turf Booking System",
                    response.getCompanyName()
            );

            assertEquals(
                    "Test Customer",
                    response.getCustomerName()
            );

            assertEquals(
                    "customer.test@example.com",
                    response.getCustomerEmail()
            );

            assertEquals(
                    "9876543210",
                    response.getCustomerContact()
            );

            ArgumentCaptor<Payment> paymentCaptor =
                    ArgumentCaptor.forClass(
                            Payment.class
                    );

            verify(paymentRepository)
                    .save(paymentCaptor.capture());

            Payment savedPayment =
                    paymentCaptor.getValue();

            assertNotNull(
                    savedPayment.getPaymentId()
            );

            assertEquals(
                    BOOKING_ID,
                    savedPayment.getBookingId()
            );

            assertEquals(
                    ACCOUNT_ID,
                    savedPayment.getAccountId()
            );

            assertEquals(
                    AMOUNT,
                    savedPayment.getAmount()
            );

            assertEquals(
                    AMOUNT_SUBUNITS,
                    savedPayment.getAmountSubunits()
            );

            assertEquals(
                    CURRENCY,
                    savedPayment.getCurrency()
            );

            assertEquals(
                    PaymentStatus.PENDING,
                    savedPayment.getStatus()
            );

            assertEquals(
                    RAZORPAY_ORDER_ID,
                    savedPayment.getRazorpayOrderId()
            );

            assertNotNull(
                    savedPayment.getCreatedAt()
            );

            assertNotNull(
                    savedPayment.getUpdatedAt()
            );
        }

        @Test
        @DisplayName(
                "should send amount, currency, receipt and booking notes to Razorpay"
        )
        void shouldCreateCorrectRazorpayOrderRequest()
                throws Exception {

            CreatePaymentRequest request =
                    createPaymentRequest();

            Order razorpayOrder =
                    mock(Order.class);

            when(
                    paymentRepository.findByBookingId(
                            BOOKING_ID
                    )
            ).thenReturn(Optional.empty());

            configureCheckoutProperties();

            when(
                    razorpayOrderClient.create(
                            any(JSONObject.class)
                    )
            ).thenReturn(razorpayOrder);

            when(
                    razorpayOrder.<String>get("id")
            ).thenReturn(RAZORPAY_ORDER_ID);

            when(
                    paymentRepository.save(
                            any(Payment.class)
                    )
            ).thenAnswer(invocation ->
                    invocation.getArgument(0)
            );

            paymentService.createPaymentOrder(
                    request
            );

            ArgumentCaptor<JSONObject>
                    orderRequestCaptor =
                    ArgumentCaptor.forClass(
                            JSONObject.class
                    );

            verify(razorpayOrderClient)
                    .create(
                            orderRequestCaptor.capture()
                    );

            JSONObject orderRequest =
                    orderRequestCaptor.getValue();

            assertEquals(
                    AMOUNT_SUBUNITS,
                    orderRequest.getLong("amount")
            );

            assertEquals(
                    CURRENCY,
                    orderRequest.getString(
                            "currency"
                    )
            );

            assertEquals(
                    BOOKING_ID,
                    orderRequest.getString(
                            "receipt"
                    )
            );

            assertEquals(
                    BOOKING_ID,
                    orderRequest
                            .getJSONObject("notes")
                            .getString("bookingId")
            );
        }

        @Test
        @DisplayName(
                "should return existing payment without creating another Razorpay order"
        )
        void shouldReturnExistingPaymentIdempotently() throws RazorpayException {

            Payment existingPayment =
                    createPendingPayment();

            when(
                    paymentRepository.findByBookingId(
                            BOOKING_ID
                    )
            ).thenReturn(
                    Optional.of(existingPayment)
            );

            /*
             * Existing payment already contains currency.
             * Only these two configuration values are read while
             * constructing the checkout response.
             */
            when(
                    razorpayProperties.getKeyId()
            ).thenReturn(
                    "rzp_test_public_key"
            );

            when(
                    razorpayProperties.getCompanyName()
            ).thenReturn(
                    "Turf Booking System"
            );

            PaymentCheckoutResponse response =
                    paymentService.createPaymentOrder(
                            createPaymentRequest()
                    );

            assertEquals(
                    PAYMENT_ID,
                    response.getPaymentId()
            );

            assertEquals(
                    BOOKING_ID,
                    response.getBookingId()
            );

            assertEquals(
                    RAZORPAY_ORDER_ID,
                    response.getRazorpayOrderId()
            );

            assertEquals(
                    AMOUNT,
                    response.getAmount()
            );

            assertEquals(
                    AMOUNT_SUBUNITS,
                    response.getAmountSubunits()
            );

            assertEquals(
                    CURRENCY,
                    response.getCurrency()
            );

            assertEquals(
                    PaymentStatus.PENDING,
                    response.getStatus()
            );

            assertEquals(
                    "rzp_test_public_key",
                    response.getRazorpayKeyId()
            );

            assertEquals(
                    "Turf Booking System",
                    response.getCompanyName()
            );

            verify(
                    razorpayOrderClient,
                    never()
            ).create(
                    any(JSONObject.class)
            );

            verify(
                    paymentRepository,
                    never()
            ).save(
                    any(Payment.class)
            );
        }

        @Test
        @DisplayName(
                "should reject amount with more than two decimal places"
        )
        void shouldRejectAmountWithTooManyDecimals() throws RazorpayException {

            CreatePaymentRequest request =
                    createPaymentRequest();

            request.setAmount(
                    new BigDecimal("1200.123")
            );

            when(
                    paymentRepository.findByBookingId(
                            BOOKING_ID
                    )
            ).thenReturn(Optional.empty());

            PaymentGatewayException exception =
                    assertThrows(
                            PaymentGatewayException.class,
                            () ->
                                    paymentService
                                            .createPaymentOrder(
                                                    request
                                            )
                    );

            assertEquals(
                    "Payment amount can contain no more than two decimal places",
                    exception.getMessage()
            );

            verify(
                    razorpayOrderClient,
                    never()
            ).create(
                    any(JSONObject.class)
            );

            verify(
                    paymentRepository,
                    never()
            ).save(
                    any(Payment.class)
            );
        }
    }

    @Nested
    @DisplayName("Verify payment preconditions")
    class VerifyPaymentPreconditionTests {

        @Test
        @DisplayName(
                "should throw when Razorpay order cannot be found"
        )
        void shouldThrowWhenPaymentNotFound() {

            VerifyPaymentRequest request =
                    createVerificationRequest();

            when(
                    paymentRepository
                            .findByRazorpayOrderId(
                                    RAZORPAY_ORDER_ID
                            )
            ).thenReturn(Optional.empty());

            PaymentNotFoundException exception =
                    assertThrows(
                            PaymentNotFoundException.class,
                            () ->
                                    paymentService
                                            .verifyPayment(
                                                    ACCOUNT_ID,
                                                    request
                                            )
                    );

            assertEquals(
                    "Payment record not found for Razorpay order: "
                            + RAZORPAY_ORDER_ID,
                    exception.getMessage()
            );

            verifyNoInteractions(bookingClient);
        }

        @Test
        @DisplayName(
                "should reject another account verifying payment"
        )
        void shouldRejectWrongAccount() {

            Payment payment =
                    createPendingPayment();

            when(
                    paymentRepository
                            .findByRazorpayOrderId(
                                    RAZORPAY_ORDER_ID
                            )
            ).thenReturn(
                    Optional.of(payment)
            );

            AccessDeniedException exception =
                    assertThrows(
                            AccessDeniedException.class,
                            () ->
                                    paymentService
                                            .verifyPayment(
                                                    OTHER_ACCOUNT_ID,
                                                    createVerificationRequest()
                                            )
                    );

            assertEquals(
                    "You can verify only your own payment",
                    exception.getMessage()
            );

            verifyNoInteractions(bookingClient);
        }

        @Test
        @DisplayName(
                "should reject verification when payment is failed"
        )
        void shouldRejectFailedPaymentVerification() {

            Payment payment =
                    createPendingPayment();

            payment.setStatus(
                    PaymentStatus.FAILED
            );

            when(
                    paymentRepository
                            .findByRazorpayOrderId(
                                    RAZORPAY_ORDER_ID
                            )
            ).thenReturn(
                    Optional.of(payment)
            );

            PaymentVerificationException exception =
                    assertThrows(
                            PaymentVerificationException.class,
                            () ->
                                    paymentService
                                            .verifyPayment(
                                                    ACCOUNT_ID,
                                                    createVerificationRequest()
                                            )
                    );

            assertEquals(
                    "Payment cannot be verified from status: FAILED",
                    exception.getMessage()
            );

            verifyNoInteractions(bookingClient);
        }

        @Test
        @DisplayName(
                "should return existing success and retry Booking Service notification"
        )
        void shouldHandleRepeatedSuccessfulVerification() {

            Payment payment =
                    createPendingPayment();

            payment.setStatus(
                    PaymentStatus.SUCCESS
            );

            payment.setRazorpayPaymentId(
                    RAZORPAY_PAYMENT_ID
            );

            when(
                    paymentRepository
                            .findByRazorpayOrderId(
                                    RAZORPAY_ORDER_ID
                            )
            ).thenReturn(
                    Optional.of(payment)
            );

            PaymentVerificationResponse response =
                    paymentService.verifyPayment(
                            ACCOUNT_ID,
                            createVerificationRequest()
                    );

            assertEquals(
                    PAYMENT_ID,
                    response.getPaymentId()
            );

            assertEquals(
                    BOOKING_ID,
                    response.getBookingId()
            );

            assertEquals(
                    "SUCCESS",
                    response.getStatus()
            );

            assertEquals(
                    "Payment was already verified",
                    response.getMessage()
            );

            ArgumentCaptor<BookingPaymentResultRequest>
                    callbackCaptor =
                    ArgumentCaptor.forClass(
                            BookingPaymentResultRequest.class
                    );

            verify(bookingClient)
                    .confirmBooking(
                            eq(BOOKING_ID),
                            callbackCaptor.capture()
                    );

            BookingPaymentResultRequest callback =
                    callbackCaptor.getValue();

            assertEquals(
                    PAYMENT_ID,
                    callback.getPaymentId()
            );

            assertEquals(
                    RAZORPAY_ORDER_ID,
                    callback.getRazorpayOrderId()
            );

            assertEquals(
                    RAZORPAY_PAYMENT_ID,
                    callback.getRazorpayPaymentId()
            );
        }
    }

    @Nested
    @DisplayName("Successful payment verification")
    class SuccessfulVerificationTests {

        @Test
        @DisplayName(
                "should verify, save success and confirm booking"
        )
        void shouldVerifyPaymentSuccessfully()
                throws Exception {

            enableTransactionExecution();

            Payment payment =
                    createPendingPayment();

            VerifyPaymentRequest request =
                    createVerificationRequest();

            com.razorpay.Payment razorpayPayment =
                    mock(
                            com.razorpay.Payment.class
                    );

            configurePendingPaymentLookup(payment);

            when(
                    paymentRepository.findById(
                            PAYMENT_ID
                    )
            ).thenReturn(
                    Optional.of(payment)
            );

            when(
                    razorpayPaymentClient.fetch(
                            RAZORPAY_PAYMENT_ID
                    )
            ).thenReturn(razorpayPayment);

            configureValidFetchedPayment(
                    razorpayPayment
            );

            when(
                    paymentRepository.saveAndFlush(
                            any(Payment.class)
                    )
            ).thenAnswer(invocation ->
                    invocation.getArgument(0)
            );

            try (
                    MockedStatic<Utils> utilsMock =
                            mockStatic(Utils.class)
            ) {

                configureSuccessfulCheckoutSignature(
                        utilsMock
                );

                PaymentVerificationResponse response =
                        paymentService.verifyPayment(
                                ACCOUNT_ID,
                                request
                        );

                assertEquals(
                        PAYMENT_ID,
                        response.getPaymentId()
                );

                assertEquals(
                        BOOKING_ID,
                        response.getBookingId()
                );

                assertEquals(
                        "SUCCESS",
                        response.getStatus()
                );

                assertEquals(
                        "Payment verified and booking confirmation initiated",
                        response.getMessage()
                );

                assertEquals(
                        PaymentStatus.SUCCESS,
                        payment.getStatus()
                );

                assertEquals(
                        RAZORPAY_PAYMENT_ID,
                        payment.getRazorpayPaymentId()
                );

                assertEquals(
                        "upi",
                        payment.getPaymentMethod()
                );

                assertNotNull(
                        payment.getPaidAt()
                );

                assertNotNull(
                        payment.getUpdatedAt()
                );

                verify(paymentRepository)
                        .saveAndFlush(payment);

                verify(bookingClient)
                        .confirmBooking(
                                eq(BOOKING_ID),
                                any(
                                        BookingPaymentResultRequest.class
                                )
                        );
            }
        }

        @Test
        @DisplayName(
                "should reject invalid Checkout signature"
        )
        void shouldRejectInvalidCheckoutSignature()
                throws Exception {

            Payment payment =
                    createPendingPayment();

            configurePendingPaymentLookup(payment);

            when(
                    razorpayProperties.getKeySecret()
            ).thenReturn(KEY_SECRET);

            try (
                    MockedStatic<Utils> utilsMock =
                            mockStatic(Utils.class)
            ) {

                utilsMock.when(() ->
                        Utils.verifyPaymentSignature(
                                any(JSONObject.class),
                                eq(KEY_SECRET)
                        )
                ).thenReturn(false);

                PaymentVerificationException exception =
                        assertThrows(
                                PaymentVerificationException.class,
                                () ->
                                        paymentService
                                                .verifyPayment(
                                                        ACCOUNT_ID,
                                                        createVerificationRequest()
                                                )
                        );

                assertEquals(
                        "Razorpay payment signature is invalid",
                        exception.getMessage()
                );

                verify(
                        razorpayPaymentClient,
                        never()
                ).fetch(anyString());

                verifyNoInteractions(bookingClient);
            }
        }

        @Test
        @DisplayName(
                "should reject fetched payment with wrong amount"
        )
        void shouldRejectWrongFetchedAmount()
                throws Exception {

            Payment payment =
                    createPendingPayment();

            com.razorpay.Payment razorpayPayment =
                    mock(
                            com.razorpay.Payment.class
                    );

            configurePendingPaymentLookup(payment);

            when(
                    razorpayPaymentClient.fetch(
                            RAZORPAY_PAYMENT_ID
                    )
            ).thenReturn(razorpayPayment);

            when(
                    razorpayPayment
                            .<String>get("order_id")
            ).thenReturn(RAZORPAY_ORDER_ID);

            when(
                    razorpayPayment
                            .<String>get("status")
            ).thenReturn("captured");

            when(
                    razorpayPayment
                            .<String>get("currency")
            ).thenReturn(CURRENCY);

            when(
                    razorpayPayment
                            .<Number>get("amount")
            ).thenReturn(100L);

            try (
                    MockedStatic<Utils> utilsMock =
                            mockStatic(Utils.class)
            ) {

                configureSuccessfulCheckoutSignature(
                        utilsMock
                );

                PaymentVerificationException exception =
                        assertThrows(
                                PaymentVerificationException.class,
                                () ->
                                        paymentService
                                                .verifyPayment(
                                                        ACCOUNT_ID,
                                                        createVerificationRequest()
                                                )
                        );

                assertEquals(
                        "Razorpay payment amount does not match",
                        exception.getMessage()
                );
            }

            verifyNoInteractions(bookingClient);
        }

        @Test
        @DisplayName(
                "should reject fetched payment that is not captured"
        )
        void shouldRejectUncapturedPayment()
                throws Exception {

            Payment payment =
                    createPendingPayment();

            com.razorpay.Payment razorpayPayment =
                    mock(
                            com.razorpay.Payment.class
                    );

            configurePendingPaymentLookup(payment);

            when(
                    razorpayPaymentClient.fetch(
                            RAZORPAY_PAYMENT_ID
                    )
            ).thenReturn(razorpayPayment);

            when(
                    razorpayPayment
                            .<String>get("order_id")
            ).thenReturn(RAZORPAY_ORDER_ID);

            when(
                    razorpayPayment
                            .<String>get("status")
            ).thenReturn("authorized");

            try (
                    MockedStatic<Utils> utilsMock =
                            mockStatic(Utils.class)
            ) {

                configureSuccessfulCheckoutSignature(
                        utilsMock
                );

                PaymentVerificationException exception =
                        assertThrows(
                                PaymentVerificationException.class,
                                () ->
                                        paymentService
                                                .verifyPayment(
                                                        ACCOUNT_ID,
                                                        createVerificationRequest()
                                                )
                        );

                assertEquals(
                        "Razorpay payment is not captured. Current status: authorized",
                        exception.getMessage()
                );
            }

            verifyNoInteractions(bookingClient);
        }

        @Test
        @DisplayName(
                "should reject fetched payment belonging to another order"
        )
        void shouldRejectDifferentRazorpayOrder()
                throws Exception {

            Payment payment =
                    createPendingPayment();

            com.razorpay.Payment razorpayPayment =
                    mock(
                            com.razorpay.Payment.class
                    );

            configurePendingPaymentLookup(payment);

            when(
                    razorpayPaymentClient.fetch(
                            RAZORPAY_PAYMENT_ID
                    )
            ).thenReturn(razorpayPayment);

            when(
                    razorpayPayment
                            .<String>get("order_id")
            ).thenReturn("order_different");

            try (
                    MockedStatic<Utils> utilsMock =
                            mockStatic(Utils.class)
            ) {

                configureSuccessfulCheckoutSignature(
                        utilsMock
                );

                PaymentVerificationException exception =
                        assertThrows(
                                PaymentVerificationException.class,
                                () ->
                                        paymentService
                                                .verifyPayment(
                                                        ACCOUNT_ID,
                                                        createVerificationRequest()
                                                )
                        );

                assertEquals(
                        "Fetched Razorpay payment belongs to another order",
                        exception.getMessage()
                );
            }

            verifyNoInteractions(bookingClient);
        }
    }

    @Nested
    @DisplayName("Razorpay webhook")
    class WebhookTests {

        @Test
        @DisplayName(
                "should reject missing webhook signature"
        )
        void shouldRejectMissingWebhookSignature() {

            WebhookVerificationException exception =
                    assertThrows(
                            WebhookVerificationException.class,
                            () ->
                                    paymentService
                                            .processRazorpayWebhook(
                                                    "{}",
                                                    null,
                                                    "event_001"
                                            )
                    );

            assertEquals(
                    "Razorpay webhook signature is missing",
                    exception.getMessage()
            );

            verifyNoInteractions(
                    paymentRepository
            );

            verifyNoInteractions(
                    bookingClient
            );
        }

        @Test
        @DisplayName(
                "should ignore webhook without payment entity"
        )
        void shouldIgnoreWebhookWithoutPaymentEntity()
                throws Exception {

            String payload = """
                    {
                      "event": "order.paid",
                      "payload": {}
                    }
                    """;

            when(
                    razorpayProperties.getWebhookSecret()
            ).thenReturn(WEBHOOK_SECRET);

            try (
                    MockedStatic<Utils> utilsMock =
                            mockStatic(Utils.class)
            ) {

                configureSuccessfulWebhookSignature(
                        utilsMock,
                        payload
                );

                paymentService.processRazorpayWebhook(
                        payload,
                        "valid-signature",
                        "event_001"
                );
            }

            verifyNoInteractions(
                    paymentRepository
            );

            verifyNoInteractions(
                    bookingClient
            );
        }

        @Test
        @DisplayName(
                "should process captured-payment webhook"
        )
        void shouldProcessCapturedPaymentWebhook()
                throws Exception {

            Payment payment =
                    createPendingPayment();

            String payload =
                    capturedWebhookPayload(
                            AMOUNT_SUBUNITS,
                            CURRENCY,
                            "captured"
                    );

            configureWebhookLookup(
                    payment
            );

            when(
                    paymentRepository.saveAndFlush(
                            payment
                    )
            ).thenReturn(payment);

            try (
                    MockedStatic<Utils> utilsMock =
                            mockStatic(Utils.class)
            ) {

                configureSuccessfulWebhookSignature(
                        utilsMock,
                        payload
                );

                paymentService.processRazorpayWebhook(
                        payload,
                        "valid-signature",
                        "event_001"
                );
            }

            assertEquals(
                    PaymentStatus.SUCCESS,
                    payment.getStatus()
            );

            assertEquals(
                    RAZORPAY_PAYMENT_ID,
                    payment.getRazorpayPaymentId()
            );

            assertEquals(
                    "upi",
                    payment.getPaymentMethod()
            );

            assertNotNull(
                    payment.getPaidAt()
            );

            verify(paymentRepository)
                    .saveAndFlush(payment);

            verify(bookingClient)
                    .confirmBooking(
                            eq(BOOKING_ID),
                            any(
                                    BookingPaymentResultRequest.class
                            )
                    );
        }

        @Test
        @DisplayName(
                "should process failed-payment webhook"
        )
        void shouldProcessFailedPaymentWebhook()
                throws Exception {

            Payment payment =
                    createPendingPayment();

            String payload =
                    failedWebhookPayload();

            configureWebhookLookup(
                    payment
            );

            when(
                    paymentRepository.saveAndFlush(
                            payment
                    )
            ).thenReturn(payment);

            try (
                    MockedStatic<Utils> utilsMock =
                            mockStatic(Utils.class)
            ) {

                configureSuccessfulWebhookSignature(
                        utilsMock,
                        payload
                );

                paymentService.processRazorpayWebhook(
                        payload,
                        "valid-signature",
                        "event_002"
                );
            }

            assertEquals(
                    PaymentStatus.FAILED,
                    payment.getStatus()
            );

            assertEquals(
                    RAZORPAY_PAYMENT_ID,
                    payment.getRazorpayPaymentId()
            );

            assertEquals(
                    "Payment declined",
                    payment.getFailureReason()
            );

            assertNotNull(
                    payment.getUpdatedAt()
            );

            verify(paymentRepository)
                    .saveAndFlush(payment);

            verify(bookingClient)
                    .failBooking(
                            eq(BOOKING_ID),
                            any(
                                    BookingPaymentResultRequest.class
                            )
                    );
        }

        @Test
        @DisplayName(
                "should reject captured webhook with incorrect amount"
        )
        void shouldRejectWebhookAmountMismatch()
                throws Exception {

            Payment payment =
                    createPendingPayment();

            String payload =
                    capturedWebhookPayload(
                            100L,
                            CURRENCY,
                            "captured"
                    );

            configureWebhookLookup(
                    payment
            );

            try (
                    MockedStatic<Utils> utilsMock =
                            mockStatic(Utils.class)
            ) {

                configureSuccessfulWebhookSignature(
                        utilsMock,
                        payload
                );

                WebhookVerificationException exception =
                        assertThrows(
                                WebhookVerificationException.class,
                                () ->
                                        paymentService
                                                .processRazorpayWebhook(
                                                        payload,
                                                        "valid-signature",
                                                        "event_003"
                                                )
                        );

                assertEquals(
                        "Razorpay payment amount does not match the expected amount",
                        exception.getMessage()
                );
            }

            verify(
                    paymentRepository,
                    never()
            ).saveAndFlush(
                    any(Payment.class)
            );

            verifyNoInteractions(
                    bookingClient
            );
        }

        @Test
        @DisplayName(
                "should reject webhook for unknown Razorpay order"
        )
        void shouldRejectUnknownWebhookOrder()
                throws Exception {

            String payload =
                    capturedWebhookPayload(
                            AMOUNT_SUBUNITS,
                            CURRENCY,
                            "captured"
                    );

            when(
                    razorpayProperties.getWebhookSecret()
            ).thenReturn(WEBHOOK_SECRET);

            when(
                    paymentRepository
                            .findByRazorpayOrderId(
                                    RAZORPAY_ORDER_ID
                            )
            ).thenReturn(Optional.empty());

            try (
                    MockedStatic<Utils> utilsMock =
                            mockStatic(Utils.class)
            ) {

                configureSuccessfulWebhookSignature(
                        utilsMock,
                        payload
                );

                PaymentNotFoundException exception =
                        assertThrows(
                                PaymentNotFoundException.class,
                                () ->
                                        paymentService
                                                .processRazorpayWebhook(
                                                        payload,
                                                        "valid-signature",
                                                        "event_004"
                                                )
                        );

                assertEquals(
                        "Payment record not found for Razorpay order: "
                                + RAZORPAY_ORDER_ID,
                        exception.getMessage()
                );
            }

            verifyNoInteractions(
                    bookingClient
            );
        }
    }

    private CreatePaymentRequest
            createPaymentRequest() {

        return CreatePaymentRequest.builder()
                .bookingId(BOOKING_ID)
                .accountId(ACCOUNT_ID)
                .amount(AMOUNT)
                .customerName("Test Customer")
                .customerEmail(
                        "customer.test@example.com"
                )
                .customerContact(
                        "9876543210"
                )
                .build();
    }

    private VerifyPaymentRequest
            createVerificationRequest() {

        return new VerifyPaymentRequest(
                RAZORPAY_PAYMENT_ID,
                RAZORPAY_ORDER_ID,
                RAZORPAY_SIGNATURE
        );
    }

    private Payment createPendingPayment() {

        LocalDateTime now =
                LocalDateTime.now();

        return Payment.builder()
                .paymentId(PAYMENT_ID)
                .bookingId(BOOKING_ID)
                .accountId(ACCOUNT_ID)
                .amount(AMOUNT)
                .amountSubunits(
                        AMOUNT_SUBUNITS
                )
                .currency(CURRENCY)
                .status(PaymentStatus.PENDING)
                .razorpayOrderId(
                        RAZORPAY_ORDER_ID
                )
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    private void configureCheckoutProperties() {

        when(
                razorpayProperties.getCurrency()
        ).thenReturn(CURRENCY);

        when(
                razorpayProperties.getKeyId()
        ).thenReturn(
                "rzp_test_public_key"
        );

        when(
                razorpayProperties.getCompanyName()
        ).thenReturn(
                "Turf Booking System"
        );
    }

    private void configurePendingPaymentLookup(
            Payment payment) {

        when(
                paymentRepository
                        .findByRazorpayOrderId(
                                RAZORPAY_ORDER_ID
                        )
        ).thenReturn(
                Optional.of(payment)
        );

        when(
                razorpayProperties.getKeySecret()
        ).thenReturn(KEY_SECRET);
    }

    private void configureValidFetchedPayment(
            com.razorpay.Payment razorpayPayment) {

        when(
                razorpayPayment
                        .<String>get("order_id")
        ).thenReturn(RAZORPAY_ORDER_ID);

        when(
                razorpayPayment
                        .<String>get("status")
        ).thenReturn("captured");

        when(
                razorpayPayment
                        .<String>get("currency")
        ).thenReturn(CURRENCY);

        when(
                razorpayPayment
                        .<Number>get("amount")
        ).thenReturn(AMOUNT_SUBUNITS);

        when(
                razorpayPayment
                        .<String>get("method")
        ).thenReturn("upi");

        when(
                razorpayPayment
                        .<Object>get("created_at")
        ).thenReturn(null);
    }

    private void configureWebhookLookup(
            Payment payment) {

        when(
                razorpayProperties.getWebhookSecret()
        ).thenReturn(WEBHOOK_SECRET);

        when(
                paymentRepository
                        .findByRazorpayOrderId(
                                RAZORPAY_ORDER_ID
                        )
        ).thenReturn(
                Optional.of(payment)
        );
    }

    private void configureSuccessfulCheckoutSignature(
            MockedStatic<Utils> utilsMock)
            throws Exception {

        utilsMock.when(() ->
                Utils.verifyPaymentSignature(
                        any(JSONObject.class),
                        eq(KEY_SECRET)
                )
        ).thenReturn(true);
    }

    private void configureSuccessfulWebhookSignature(
            MockedStatic<Utils> utilsMock,
            String payload)
            throws Exception {

        utilsMock.when(() ->
                Utils.verifyWebhookSignature(
                        payload,
                        "valid-signature",
                        WEBHOOK_SECRET
                )
        ).thenReturn(true);
    }

    private String capturedWebhookPayload(
            long amount,
            String currency,
            String status) {

        return """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "%s",
                        "order_id": "%s",
                        "amount": %d,
                        "currency": "%s",
                        "status": "%s",
                        "method": "upi"
                      }
                    }
                  }
                }
                """.formatted(
                        RAZORPAY_PAYMENT_ID,
                        RAZORPAY_ORDER_ID,
                        amount,
                        currency,
                        status
                );
    }

    private String failedWebhookPayload() {

        return """
                {
                  "event": "payment.failed",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "%s",
                        "order_id": "%s",
                        "error_description": "Payment declined"
                      }
                    }
                  }
                }
                """.formatted(
                        RAZORPAY_PAYMENT_ID,
                        RAZORPAY_ORDER_ID
                );
    }

    /**
     * Executes TransactionTemplate callbacks immediately
     * without opening a real database transaction.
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
}
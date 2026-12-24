package com.turf_management.payment_service.service;

import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

import org.json.JSONObject;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.razorpay.Order;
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

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final RazorpayClient razorpayClient;
    private final RazorpayProperties razorpayProperties;
    private final BookingClient bookingClient;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;
    
    @Override
    @Transactional
    public PaymentCheckoutResponse createPaymentOrder(
            CreatePaymentRequest request) {

        Payment existingPayment =
                paymentRepository.findByBookingId(
                        request.getBookingId()
                ).orElse(null);

        if (existingPayment != null) {
            return toCheckoutResponse(
                    existingPayment,
                    request
            );
        }

        long amountSubunits;

        try {
            amountSubunits =
                    request.getAmount()
                            .movePointRight(2)
                            .setScale(
                                    0,
                                    RoundingMode.UNNECESSARY
                            )
                            .longValueExact();

        } catch (ArithmeticException exception) {
            throw new PaymentGatewayException(
                    "Payment amount can contain no more than two decimal places",
                    exception
            );
        }

        Order razorpayOrder;

        try {
            JSONObject orderRequest =
                    new JSONObject();

            orderRequest.put(
                    "amount",
                    amountSubunits
            );

            orderRequest.put(
                    "currency",
                    razorpayProperties.getCurrency()
            );

            orderRequest.put(
                    "receipt",
                    request.getBookingId()
            );

            JSONObject notes =
                    new JSONObject();

            notes.put(
                    "bookingId",
                    request.getBookingId()
            );

            orderRequest.put("notes", notes);

            razorpayOrder =
                    razorpayClient.orders.create(
                            orderRequest
                    );

        } catch (RazorpayException exception) {
            throw new PaymentGatewayException(
                    "Razorpay order creation failed",
                    exception
            );
        }

        LocalDateTime now =
                LocalDateTime.now();

        Payment payment = Payment.builder()
                .paymentId(
                        UUID.randomUUID().toString()
                )
                .bookingId(
                        request.getBookingId()
                )
                .accountId(
                        request.getAccountId()
                )
                .amount(request.getAmount())
                .amountSubunits(amountSubunits)
                .currency(
                        razorpayProperties.getCurrency()
                )
                .status(PaymentStatus.PENDING)
                .razorpayOrderId(
                        razorpayOrder.get("id")
                )
                .createdAt(now)
                .updatedAt(now)
                .build();

        Payment savedPayment =
                paymentRepository.save(payment);

        return toCheckoutResponse(
                savedPayment,
                request
        );
    }
    
    
    @Override
    public void processRazorpayWebhook(
            String rawPayload,
            String signature,
            String eventId) {

        verifyWebhookSignature(
                rawPayload,
                signature
        );

        try {
            JsonNode root =
                    objectMapper.readTree(rawPayload);

            String event =
                    root.path("event").asText();

            JsonNode paymentNode =
                    root.path("payload")
                            .path("payment")
                            .path("entity");

            if (paymentNode.isMissingNode()
                    || paymentNode.isEmpty()) {

                /*
                 * Ignore unrelated events that do not contain
                 * a payment entity.
                 */
                return;
            }

            String razorpayOrderId =
                    paymentNode.path("order_id")
                            .asText();

            String razorpayPaymentId =
                    paymentNode.path("id")
                            .asText();

            if (razorpayOrderId == null
                    || razorpayOrderId.isBlank()) {

                throw new WebhookVerificationException(
                        "Webhook does not contain a Razorpay order ID"
                );
            }

            Payment payment =
                    paymentRepository
                            .findByRazorpayOrderId(
                                    razorpayOrderId
                            )
                            .orElseThrow(() ->
                                    new PaymentNotFoundException(
                                            "Payment record not found for Razorpay order: "
                                                    + razorpayOrderId
                                    )
                            );

            if ("payment.captured".equals(event)) {

                processSuccessfulPayment(
                        payment,
                        razorpayPaymentId,
                        paymentNode
                );

            } else if ("payment.failed".equals(event)) {

                processFailedPayment(
                        payment,
                        razorpayPaymentId,
                        paymentNode
                );
            }

        } catch (PaymentNotFoundException
                | WebhookVerificationException exception) {

            throw exception;

        } catch (Exception exception) {

            throw new WebhookVerificationException(
                    "Razorpay webhook payload could not be processed",
                    exception
            );
        }
    }

    
    
    private PaymentCheckoutResponse toCheckoutResponse(
            Payment payment,
            CreatePaymentRequest request) {

        return PaymentCheckoutResponse.builder()
                .paymentId(payment.getPaymentId())
                .bookingId(payment.getBookingId())
                .razorpayOrderId(
                        payment.getRazorpayOrderId()
                )
                .razorpayKeyId(
                        razorpayProperties.getKeyId()
                )
                .amount(payment.getAmount())
                .amountSubunits(
                        payment.getAmountSubunits()
                )
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .companyName(
                        razorpayProperties.getCompanyName()
                )
                .customerName(
                        request.getCustomerName()
                )
                .customerEmail(
                        request.getCustomerEmail()
                )
                .customerContact(
                        request.getCustomerContact()
                )
                .build();
    }
    
    
    
    private void verifyWebhookSignature(
            String rawPayload,
            String signature) {

        if (signature == null
                || signature.isBlank()) {

            throw new WebhookVerificationException(
                    "Razorpay webhook signature is missing"
            );
        }

        try {
            boolean valid =
                    Utils.verifyWebhookSignature(
                            rawPayload,
                            signature,
                            razorpayProperties
                                    .getWebhookSecret()
                    );

            if (!valid) {
                throw new WebhookVerificationException(
                        "Razorpay webhook signature is invalid"
                );
            }

        } catch (RazorpayException exception) {

            throw new WebhookVerificationException(
                    "Razorpay webhook signature verification failed",
                    exception
            );
        }
    }
    
    
    private void processFailedPayment(
            Payment payment,
            String razorpayPaymentId,
            JsonNode paymentNode) {

        if (payment.getStatus()
                == PaymentStatus.FAILED) {

            notifyBookingFailure(payment);
            return;
        }

        if (payment.getStatus()
                != PaymentStatus.PENDING) {

            return;
        }

        LocalDateTime now =
                LocalDateTime.now();

        payment.setStatus(PaymentStatus.FAILED);
        payment.setRazorpayPaymentId(
                razorpayPaymentId
        );
        payment.setFailureReason(
                paymentNode.path(
                        "error_description"
                ).asText("Payment failed")
        );
        payment.setUpdatedAt(now);

        paymentRepository.saveAndFlush(payment);

        notifyBookingFailure(payment);
    }
    
    private void processSuccessfulPayment(
            Payment payment,
            String razorpayPaymentId,
            JsonNode paymentNode) {

        if (payment.getStatus()
                == PaymentStatus.SUCCESS) {

            notifyBookingSuccess(payment);
            return;
        }

        if (payment.getStatus()
                != PaymentStatus.PENDING) {

            return;
        }

        long receivedAmount =
                paymentNode.path("amount")
                        .asLong();

        String receivedCurrency =
                paymentNode.path("currency")
                        .asText();

        String receivedStatus =
                paymentNode.path("status")
                        .asText();

        if (receivedAmount
                != payment.getAmountSubunits()) {

            throw new WebhookVerificationException(
                    "Razorpay payment amount does not match the expected amount"
            );
        }

        if (!payment.getCurrency()
                .equals(receivedCurrency)) {

            throw new WebhookVerificationException(
                    "Razorpay payment currency does not match"
            );
        }

        if (!"captured".equals(receivedStatus)) {
            throw new WebhookVerificationException(
                    "Razorpay payment is not captured"
            );
        }

        LocalDateTime now =
                LocalDateTime.now();

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setRazorpayPaymentId(
                razorpayPaymentId
        );
        payment.setPaymentMethod(
                paymentNode.path("method")
                        .asText(null)
        );
        payment.setPaidAt(now);
        payment.setUpdatedAt(now);

        paymentRepository.saveAndFlush(payment);

        notifyBookingSuccess(payment);
    }
    
    private void notifyBookingFailure(
            Payment payment) {

        bookingClient.failBooking(
                payment.getBookingId(),
                BookingPaymentResultRequest.builder()
                        .paymentId(
                                payment.getPaymentId()
                        )
                        .razorpayOrderId(
                                payment.getRazorpayOrderId()
                        )
                        .razorpayPaymentId(
                                payment.getRazorpayPaymentId()
                        )
                        .build()
        );
    }
    
    
    
    
    
//    private void notifyBookingSuccess(
//            Payment payment) {
//
//        bookingClient.confirmBooking(
//                payment.getBookingId(),
//                BookingPaymentResultRequest.builder()
//                        .paymentId(
//                                payment.getPaymentId()
//                        )
//                        .razorpayOrderId(
//                                payment.getRazorpayOrderId()
//                        )
//                        .razorpayPaymentId(
//                                payment.getRazorpayPaymentId()
//                        )
//                        .build()
//        );
//    }
//


    
@Override
public PaymentVerificationResponse verifyPayment(
        Long authenticatedAccountId,
        VerifyPaymentRequest request) {

    Payment payment =
            paymentRepository
                    .findByRazorpayOrderId(
                            request.getRazorpayOrderId()
                    )
                    .orElseThrow(() ->
                            new PaymentNotFoundException(
                                    "Payment record not found for Razorpay order: "
                                            + request.getRazorpayOrderId()
                            )
                    );

    if (!payment.getAccountId()
            .equals(authenticatedAccountId)) {

        throw new AccessDeniedException(
                "You can verify only your own payment"
        );
    }

    /*
     * Makes repeated verification requests idempotent.
     */
    if (payment.getStatus()
            == PaymentStatus.SUCCESS) {

        notifyBookingSuccess(payment);

        return buildVerificationResponse(
                payment,
                "Payment was already verified"
        );
    }

    if (payment.getStatus()
            != PaymentStatus.PENDING) {

        throw new PaymentVerificationException(
                "Payment cannot be verified from status: "
                        + payment.getStatus()
        );
    }

    verifyCheckoutSignature(
            payment,
            request
    );

    com.razorpay.Payment razorpayPayment =
            fetchAndValidateRazorpayPayment(
                    payment,
                    request.getRazorpayPaymentId()
            );

    Payment savedPayment =
            saveSuccessfulPayment(
                    payment,
                    request,
                    razorpayPayment
            );

    /*
     * Payment SUCCESS is committed before the call
     * to Booking Service.
     */
    notifyBookingSuccess(savedPayment);

    return buildVerificationResponse(
            savedPayment,
            "Payment verified and booking confirmation initiated"
    );
}


private void verifyCheckoutSignature(
        Payment payment,
        VerifyPaymentRequest request) {

    if (!payment.getRazorpayOrderId()
            .equals(request.getRazorpayOrderId())) {

        throw new PaymentVerificationException(
                "Razorpay order ID does not match the payment record"
        );
    }

    try {
        JSONObject attributes =
                new JSONObject();

        /*
         * Use the order ID stored in Payment Service,
         * not an arbitrary order ID supplied by the browser.
         */
        attributes.put(
                "razorpay_order_id",
                payment.getRazorpayOrderId()
        );

        attributes.put(
                "razorpay_payment_id",
                request.getRazorpayPaymentId()
        );

        attributes.put(
                "razorpay_signature",
                request.getRazorpaySignature()
        );

        boolean valid =
                Utils.verifyPaymentSignature(
                        attributes,
                        razorpayProperties.getKeySecret()
                );

        if (!valid) {
            throw new PaymentVerificationException(
                    "Razorpay payment signature is invalid"
            );
        }

    } catch (RazorpayException exception) {

        throw new PaymentVerificationException(
                "Razorpay payment signature verification failed",
                exception
        );
    }
}    
    


private com.razorpay.Payment
        fetchAndValidateRazorpayPayment(
                Payment localPayment,
                String razorpayPaymentId) {

    try {
        com.razorpay.Payment razorpayPayment =
                razorpayClient.payments.fetch(
                        razorpayPaymentId
                );

        String receivedOrderId =
                razorpayPayment.get("order_id");

        String receivedStatus =
                razorpayPayment.get("status");

        String receivedCurrency =
                razorpayPayment.get("currency");

        Number receivedAmount =
                razorpayPayment.get("amount");

        if (!localPayment.getRazorpayOrderId()
                .equals(receivedOrderId)) {

            throw new PaymentVerificationException(
                    "Fetched Razorpay payment belongs to another order"
            );
        }

        if (!"captured".equals(receivedStatus)) {

            throw new PaymentVerificationException(
                    "Razorpay payment is not captured. Current status: "
                            + receivedStatus
            );
        }

        if (!localPayment.getCurrency()
                .equals(receivedCurrency)) {

            throw new PaymentVerificationException(
                    "Razorpay payment currency does not match"
            );
        }

        if (receivedAmount == null
                || receivedAmount.longValue()
                != localPayment.getAmountSubunits()) {

            throw new PaymentVerificationException(
                    "Razorpay payment amount does not match"
            );
        }

        return razorpayPayment;

    } catch (RazorpayException exception) {

        throw new PaymentVerificationException(
                "Unable to fetch Razorpay payment details",
                exception
        );
    }
} 
    

private Payment saveSuccessfulPayment(
        Payment payment,
        VerifyPaymentRequest request,
        com.razorpay.Payment razorpayPayment) {

    Payment savedPayment =
            transactionTemplate.execute(status -> {

                Payment currentPayment =
                        paymentRepository
                                .findById(
                                        payment.getPaymentId()
                                )
                                .orElseThrow(() ->
                                        new PaymentNotFoundException(
                                                "Payment not found with ID: "
                                                        + payment.getPaymentId()
                                        )
                                );

                if (currentPayment.getStatus()
                        == PaymentStatus.SUCCESS) {

                    return currentPayment;
                }

                if (currentPayment.getStatus()
                        != PaymentStatus.PENDING) {

                    throw new PaymentVerificationException(
                            "Payment is no longer pending"
                    );
                }

                LocalDateTime now =
                        LocalDateTime.now();

                currentPayment.setStatus(
                        PaymentStatus.SUCCESS
                );

                currentPayment.setRazorpayPaymentId(
                        request.getRazorpayPaymentId()
                );

                currentPayment.setPaymentMethod(
                        razorpayPayment.get("method")
                );

                Object createdAtValue =
                        razorpayPayment.get("created_at");

                if (createdAtValue instanceof java.util.Date createdAtDate) {

                    currentPayment.setPaidAt(
                            LocalDateTime.ofInstant(
                                    createdAtDate.toInstant(),
                                    ZoneId.systemDefault()
                            )
                    );

                } else if (createdAtValue instanceof Number createdAtNumber) {

                    /*
                     * Fallback in case another SDK version returns
                     * the Unix timestamp in seconds.
                     */
                    currentPayment.setPaidAt(
                            LocalDateTime.ofInstant(
                                    Instant.ofEpochSecond(
                                            createdAtNumber.longValue()
                                    ),
                                    ZoneId.systemDefault()
                            )
                    );

                } else {

                    currentPayment.setPaidAt(now);
                }
                currentPayment.setUpdatedAt(now);

                return paymentRepository.saveAndFlush(
                        currentPayment
                );
            });

    if (savedPayment == null) {
        throw new PaymentVerificationException(
                "Payment update could not be completed"
        );
    }

    return savedPayment;
}


    
private void notifyBookingSuccess(
        Payment payment) {

    bookingClient.confirmBooking(
            payment.getBookingId(),
            BookingPaymentResultRequest.builder()
                    .paymentId(
                            payment.getPaymentId()
                    )
                    .razorpayOrderId(
                            payment.getRazorpayOrderId()
                    )
                    .razorpayPaymentId(
                            payment.getRazorpayPaymentId()
                    )
                    .build()
    );
}
    
    
private PaymentVerificationResponse
buildVerificationResponse(
        Payment payment,
        String message) {

return PaymentVerificationResponse.builder()
    .paymentId(
            payment.getPaymentId()
    )
    .bookingId(
            payment.getBookingId()
    )
    .status(
            payment.getStatus().name()
    )
    .message(message)
    .build();
}   
}
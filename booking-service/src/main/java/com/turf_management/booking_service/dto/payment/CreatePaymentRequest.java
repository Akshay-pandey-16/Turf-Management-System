package com.turf_management.booking_service.dto.payment;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreatePaymentRequest {

    private String bookingId;

    private Long accountId;

    private BigDecimal amount;

    private String customerName;

    private String customerEmail;

    private String customerContact;
}
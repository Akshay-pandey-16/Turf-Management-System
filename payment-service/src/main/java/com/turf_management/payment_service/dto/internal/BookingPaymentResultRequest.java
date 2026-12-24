package com.turf_management.payment_service.dto.internal;

import jakarta.validation.constraints.NotBlank;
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
public class BookingPaymentResultRequest {

	
	@NotBlank
    private String paymentId;

	@NotBlank
    private String razorpayOrderId;

    private String razorpayPaymentId;
}
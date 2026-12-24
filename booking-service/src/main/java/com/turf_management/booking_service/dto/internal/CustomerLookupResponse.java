package com.turf_management.booking_service.dto.internal;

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
public class CustomerLookupResponse {

    private Long customerId;

    private Long accountId;

    private String email;

    private String fullName;

    private String contactNumber;
}
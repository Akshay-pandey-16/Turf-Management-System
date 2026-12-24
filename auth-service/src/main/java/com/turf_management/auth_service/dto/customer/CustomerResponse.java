package com.turf_management.auth_service.dto.customer;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Builder
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CustomerResponse {
	
	private Long accountId;
	private Long customerId;
	private String fullName;
	private String email;
	private String contactNumber;
}

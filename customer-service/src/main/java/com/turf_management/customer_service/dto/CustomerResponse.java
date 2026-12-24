package com.turf_management.customer_service.dto;



import com.turf_management.customer_service.entity.Role;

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
	private Role role;
}

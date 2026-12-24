package com.turf_management.auth_service.dto;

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
public class CommonRegisterResponse {
	private Long accountId;
	private Long customerId;
	private String fullName;
	private String email;
	private String contactNumber;
	private String role;
	private String message;
}





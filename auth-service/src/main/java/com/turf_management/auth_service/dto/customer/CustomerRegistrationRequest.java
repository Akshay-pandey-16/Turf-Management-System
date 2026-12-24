package com.turf_management.auth_service.dto.customer;



import com.turf_management.auth_service.entity.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CustomerRegistrationRequest {

	@NotNull(message= "UserId is missing")
	@Positive
	private Long accountId;
	
	private String fullName;
	
	private String email;

	@NotNull(message="Role is required")
	private Role role;
	
	
	private String contactNumber;
}
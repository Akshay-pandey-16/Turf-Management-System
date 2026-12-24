package com.turf_management.customer_service.dto;

import com.turf_management.customer_service.entity.Role;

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
	
	
	@NotBlank(message= "Full Name is required")
	@Size(
			min=3,
			max = 50,
			message = "Full Name must contain between 3 and 50 characters"
			)
	private String fullName;
	
	
	@NotBlank(message= "Email is required")
	@Email(message= "Enter a valid email address")
	@Pattern(
			regexp = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$",
			message= "Enter valid email address"
			)
	private String email;
	
	@NotNull(message="Role is required")
	private Role role;
	
	
	@NotBlank(message = "Contact number is required")
	@Pattern(
			regexp = "^[0-9]{10}$",
			message= "Contact number must contain exactly 10 digits"
			)
	private String contactNumber;

/*
	
	{
  "username": "maaz",
  "password": "Password123",
  "email": "maaz@example.com",
  "contactNumber": "9876543210"
}
	
	*/

}

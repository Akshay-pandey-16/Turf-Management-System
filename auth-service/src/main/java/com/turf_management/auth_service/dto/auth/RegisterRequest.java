package com.turf_management.auth_service.dto.auth;


import com.turf_management.auth_service.entity.Role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterRequest {
	
	@NotBlank(message="Email is required")
	@Pattern(regexp= "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$",message="Enter valid Email Id")
//	@Size(min=4, max=20, message="Username must contain 4 to 20 characters")
	private String email;
	
	
	@NotBlank(message="Password is required")
	@Size(min=8, max=72,  message="Password must contain at least 8 and max 72 characters")
	private String password;
//	
//	@NotBlank(message="Role is required")
//	private String role;
}

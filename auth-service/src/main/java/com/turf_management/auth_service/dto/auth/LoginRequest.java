package com.turf_management.auth_service.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class LoginRequest {
	
	@NotBlank(message="User Email is required")
	private String email;
	
	@NotBlank(message = "Password is required")
	private String password;
}

package com.turf_management.auth_service.controller;



import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.turf_management.auth_service.dto.CommonRegisterRequest;
import com.turf_management.auth_service.dto.CommonRegisterResponse;
import com.turf_management.auth_service.dto.auth.AuthResponse;
import com.turf_management.auth_service.dto.auth.LoginRequest;
import com.turf_management.auth_service.dto.auth.RegisterRequest;
import com.turf_management.auth_service.dto.auth.RegisterResponse;
import com.turf_management.auth_service.exception.InvalidCredentialsException;
//import com.turf_management.auth_service.exception.InvalidCredentialsException;
import com.turf_management.auth_service.service.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/auth")
public class AuthController {
	private final AuthService authService;
	
	@PostMapping("/customers/register")
	public ResponseEntity<CommonRegisterResponse> registerCustomer( @Valid @RequestBody CommonRegisterRequest request ){
		CommonRegisterResponse response = authService.registerCustomer(request);
		
		return ResponseEntity
				.status(HttpStatus.CREATED)
				.body(response);
	}
	
    @PostMapping("/owners/register")
    public ResponseEntity<CommonRegisterResponse> registerOwner(
            @Valid @RequestBody CommonRegisterRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(authService.registerOwner(request));
    }
	
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) throws InvalidCredentialsException{

        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }
    
    
    
    
//    for self-testing
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentAccount(
            @AuthenticationPrincipal Jwt jwt) {

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("accountId", jwt.getClaim("accountId"));
        response.put("username", jwt.getSubject());
        response.put("role", jwt.getClaimAsString("role"));

        return ResponseEntity.ok(response);
    }

}
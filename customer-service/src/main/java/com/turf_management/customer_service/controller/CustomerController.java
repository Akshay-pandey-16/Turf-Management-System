package com.turf_management.customer_service.controller;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


import com.turf_management.customer_service.Service.CustomerService;
import com.turf_management.customer_service.dto.CustomerRegistrationRequest;
import com.turf_management.customer_service.dto.CustomerResponse;
import com.turf_management.customer_service.dto.UpdateCustomerProfileRequest;
import com.turf_management.customer_service.exception.InvalidTokenClaimsException;

import jakarta.validation.Valid;
import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;


@RestController
@RequestMapping("/api/customers")
public class CustomerController {
	
	private final CustomerService customerService;
		
	public CustomerController(CustomerService customerService) {
		super();
		this.customerService = customerService;
	}

	@GetMapping("/{id}")
	public ResponseEntity<CustomerResponse> getCustomerById(@PathVariable Long id) {
		CustomerResponse response = customerService.getCustomerById(id);
		
		return ResponseEntity.ok(response);
	}
	
//	Internal Apis
	
	@PostMapping("/internal/profile")
	public ResponseEntity<CustomerResponse> createCustomerProfile(@Valid @RequestBody CustomerRegistrationRequest request){
		CustomerResponse response = customerService.registerCustomer(request);
		
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}  
	
	
	
	@GetMapping("/internal/by-account/{accountId}")
	public ResponseEntity<CustomerResponse>
	        getCustomerByAccountId(
	                @PathVariable Long accountId) {

	    CustomerResponse response =
	            customerService.getCustomerByAccountId(
	                    accountId
	            );

	    return ResponseEntity.ok(response);
	}
	
	
	@PutMapping("/me")
	public ResponseEntity<CustomerResponse> updateMyProfile(
	        @AuthenticationPrincipal Jwt jwt,
	        @Valid @RequestBody
	        UpdateCustomerProfileRequest request) throws InvalidTokenClaimsException {

	    Long accountId = extractAccountId(jwt);

	    CustomerResponse response =
	            customerService.updateMyProfile(
	                    accountId,
	                    request
	            );

	    return ResponseEntity.ok(response);
	}
	
	@GetMapping("/check")
	public ResponseEntity<String> testing (){
		return ResponseEntity.ok("Hello");
	}
	
	
	private Long extractAccountId(Jwt jwt) throws InvalidTokenClaimsException {

	    Object accountIdClaim =
	            jwt.getClaim("accountId");

	    if (accountIdClaim == null) {
	        throw new InvalidTokenClaimsException(
	                "Authenticated token does not contain an account ID"
	        );
	    }

	    if (accountIdClaim instanceof Number number) {
	        return number.longValue();
	    }

	    try {
	        return Long.valueOf(accountIdClaim.toString());
	    } catch (NumberFormatException exception) {
	        throw new InvalidTokenClaimsException(
	                "Authenticated token contains an invalid account ID"
	        );
	    }
	}
	
	@GetMapping
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<List<CustomerResponse>>
	        getAllCustomers() {

	    return ResponseEntity.ok(
	            customerService.getAllCustomers()
	    );
	}
	
}

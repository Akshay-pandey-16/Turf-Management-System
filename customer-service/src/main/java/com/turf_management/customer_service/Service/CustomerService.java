package com.turf_management.customer_service.Service;

import java.util.List;


//import org.springframework.stereotype.Service;

import com.turf_management.customer_service.dto.CustomerRegistrationRequest;
import com.turf_management.customer_service.dto.CustomerResponse;
import com.turf_management.customer_service.dto.UpdateCustomerProfileRequest;


public interface CustomerService {
	CustomerResponse registerCustomer(
			CustomerRegistrationRequest request);
	
	CustomerResponse getCustomerById(Long id);
	boolean existsByAccountId(Long accountId);
	CustomerResponse updateMyProfile(
	        Long accountId,
	        UpdateCustomerProfileRequest request);
	
    CustomerResponse getCustomerByAccountId(Long accountId);
    List<CustomerResponse> getAllCustomers();
//	CustomerResponse editCustomerProfile (CustomerEditRequest request);
}

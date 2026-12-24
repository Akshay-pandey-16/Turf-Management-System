package com.turf_management.auth_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.turf_management.auth_service.config.CustomerClientConfig;
import com.turf_management.auth_service.dto.customer.CustomerRegistrationRequest;
import com.turf_management.auth_service.dto.customer.CustomerResponse;

import jakarta.validation.Valid;

@FeignClient(
        name = "CUSTOMER-SERVICE",
        configuration = CustomerClientConfig.class
)
public interface CustomerClient {

    @PostMapping("/api/customers/internal/profile")
    CustomerResponse createCustomerProfile(
            @Valid
            @RequestBody
            CustomerRegistrationRequest customer
    );
}
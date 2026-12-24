package com.turf_management.booking_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.turf_management.booking_service.config.InternalFeignConfig;
import com.turf_management.booking_service.dto.internal.CustomerLookupResponse;

@FeignClient(
        name = "CUSTOMER-SERVICE",
        configuration = InternalFeignConfig.class
)
public interface CustomerClient {

    @GetMapping(
            "/api/customers/internal/by-account/{accountId}"
    )
    CustomerLookupResponse getCustomerByAccountId(
            @PathVariable Long accountId);
}
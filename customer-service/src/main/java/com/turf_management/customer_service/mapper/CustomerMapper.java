package com.turf_management.customer_service.mapper;

import java.util.Locale;

import org.springframework.stereotype.Component;

import com.turf_management.customer_service.dto.CustomerRegistrationRequest;
import com.turf_management.customer_service.dto.CustomerResponse;
import com.turf_management.customer_service.entity.Customer;

@Component
public class CustomerMapper {

    public Customer toEntity(
            CustomerRegistrationRequest request) {

        return Customer.builder()
                .accountId(request.getAccountId())
                .fullName(request.getFullName().trim())
                .email(
                        request.getEmail()
                                .trim()
                                .toLowerCase(Locale.ROOT)
                )
                .contactNumber(
                        request.getContactNumber().trim()
                )
                .role(request.getRole())
                .build();
    }

    public CustomerResponse toResponse(
            Customer customer) {

        return CustomerResponse.builder()
                .accountId(customer.getAccountId())
                .customerId(customer.getCustomerId())
                .fullName(customer.getFullName())
                .email(customer.getEmail())
                .contactNumber(customer.getContactNumber())
                .role(customer.getRole())
                .build();
    }
}
package com.turf_management.customer_service.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.turf_management.customer_service.dto.CustomerRegistrationRequest;
import com.turf_management.customer_service.dto.CustomerResponse;
import com.turf_management.customer_service.entity.Customer;
import com.turf_management.customer_service.entity.Role;

class CustomerMapperTest {

    private CustomerMapper customerMapper;

    @BeforeEach
    void setUp() {
        customerMapper = new CustomerMapper();
    }

    @Test
    @DisplayName(
            "should map registration request to normalized entity"
    )
    void shouldMapRequestToEntity() {

        CustomerRegistrationRequest request =
                CustomerRegistrationRequest.builder()
                        .accountId(13L)
                        .fullName(
                                "  Test Customer  "
                        )
                        .email(
                                "  CUSTOMER.TEST@EXAMPLE.COM  "
                        )
                        .contactNumber(
                                "  9876543210  "
                        )
                        .role(Role.CUSTOMER)
                        .build();

        Customer customer =
                customerMapper.toEntity(request);

        assertNull(customer.getCustomerId());

        assertEquals(
                13L,
                customer.getAccountId()
        );

        assertEquals(
                "Test Customer",
                customer.getFullName()
        );

        assertEquals(
                "customer.test@example.com",
                customer.getEmail()
        );

        assertEquals(
                "9876543210",
                customer.getContactNumber()
        );

        assertEquals(
                Role.CUSTOMER,
                customer.getRole()
        );
    }

    @Test
    @DisplayName(
            "should map customer entity to response"
    )
    void shouldMapEntityToResponse() {

        Customer customer =
                Customer.builder()
                        .customerId(7L)
                        .accountId(13L)
                        .fullName("Test Customer")
                        .email(
                                "customer.test@example.com"
                        )
                        .contactNumber(
                                "9876543210"
                        )
                        .role(Role.CUSTOMER)
                        .build();

        CustomerResponse response =
                customerMapper.toResponse(customer);

        assertEquals(
                7L,
                response.getCustomerId()
        );

        assertEquals(
                13L,
                response.getAccountId()
        );

        assertEquals(
                "Test Customer",
                response.getFullName()
        );

        assertEquals(
                "customer.test@example.com",
                response.getEmail()
        );

        assertEquals(
                "9876543210",
                response.getContactNumber()
        );

        assertEquals(
                Role.CUSTOMER,
                response.getRole()
        );
    }
}
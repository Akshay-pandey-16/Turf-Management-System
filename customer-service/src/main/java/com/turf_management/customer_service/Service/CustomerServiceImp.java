package com.turf_management.customer_service.Service;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.turf_management.customer_service.dto.CustomerRegistrationRequest;
import com.turf_management.customer_service.dto.CustomerResponse;
import com.turf_management.customer_service.dto.UpdateCustomerProfileRequest;
import com.turf_management.customer_service.entity.Customer;
import com.turf_management.customer_service.exception.CustomerAlreadyExistsException;
import com.turf_management.customer_service.exception.CustomerNotFoundException;
import com.turf_management.customer_service.mapper.CustomerMapper;
import com.turf_management.customer_service.repository.CustomerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomerServiceImp implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    @Override
    @Transactional
    public CustomerResponse registerCustomer(
            CustomerRegistrationRequest request) {

        String normalizedEmail =
                request.getEmail()
                        .trim()
                        .toLowerCase(Locale.ROOT);

        if (customerRepository.existsByEmail(
                normalizedEmail)) {

            throw new CustomerAlreadyExistsException(
                    "Email is already registered"
            );
        }

        /*
         * Do not use existsById() here.
         * existsById() checks customerId, not accountId.
         */
        if (customerRepository.existsByAccountId(
                request.getAccountId())) {

            throw new CustomerAlreadyExistsException(
                    "A customer profile already exists for this account"
            );
        }

        request.setEmail(normalizedEmail);

        Customer customer =
                customerMapper.toEntity(request);

        Customer savedCustomer =
                customerRepository.save(customer);

        return customerMapper.toResponse(savedCustomer);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(
            Long customerId) {

        Customer customer =
                customerRepository.findById(customerId)
                        .orElseThrow(() ->
                                new CustomerNotFoundException(
                                        "Customer not found with ID: "
                                                + customerId
                                )
                        );

        return customerMapper.toResponse(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerByAccountId(
            Long accountId) {

        Customer customer =
                customerRepository.findByAccountId(accountId)
                        .orElseThrow(() ->
                                new CustomerNotFoundException(
                                        "Customer profile not found for account ID: "
                                                + accountId
                                )
                        );

        return customerMapper.toResponse(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByAccountId(
            Long accountId) {

        return customerRepository.existsByAccountId(
                accountId
        );
    }

    @Override
    @Transactional
    public CustomerResponse updateMyProfile(
            Long accountId,
            UpdateCustomerProfileRequest request) {

        Customer customer =
                customerRepository.findByAccountId(accountId)
                        .orElseThrow(() ->
                                new CustomerNotFoundException(
                                        "Customer profile not found for the authenticated account"
                                )
                        );

        customer.setFullName(
                request.getFullName().trim()
        );

        customer.setContactNumber(
                request.getContactNumber().trim()
        );

        Customer updatedCustomer =
                customerRepository.save(customer);

        return customerMapper.toResponse(updatedCustomer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers() {

        return customerRepository.findAll()
                .stream()
                .map(customerMapper::toResponse)
                .toList();
    }
}


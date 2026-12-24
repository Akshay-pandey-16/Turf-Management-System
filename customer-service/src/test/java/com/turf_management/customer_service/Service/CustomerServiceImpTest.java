package com.turf_management.customer_service.Service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.turf_management.customer_service.dto.CustomerRegistrationRequest;
import com.turf_management.customer_service.dto.CustomerResponse;
import com.turf_management.customer_service.dto.UpdateCustomerProfileRequest;
import com.turf_management.customer_service.entity.Customer;
import com.turf_management.customer_service.entity.Role;
import com.turf_management.customer_service.exception.CustomerAlreadyExistsException;
import com.turf_management.customer_service.exception.CustomerNotFoundException;
import com.turf_management.customer_service.mapper.CustomerMapper;
import com.turf_management.customer_service.repository.CustomerRepository;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImpTest {

    private static final Long CUSTOMER_ID = 7L;
    private static final Long ACCOUNT_ID = 13L;

    private static final String EMAIL =
            "customer.test@example.com";

    private static final String FULL_NAME =
            "Test Customer";

    private static final String CONTACT_NUMBER =
            "9876543210";

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerMapper customerMapper;

    private CustomerServiceImp customerService;

    @BeforeEach
    void setUp() {

        customerService = new CustomerServiceImp(
                customerRepository,
                customerMapper
        );
    }

    @Nested
    @DisplayName("Customer registration")
    class RegistrationTests {

        @Test
        @DisplayName(
                "should register customer successfully"
        )
        void shouldRegisterCustomerSuccessfully() {

            CustomerRegistrationRequest request =
                    createRegistrationRequest(
                            EMAIL
                    );

            Customer customer =
                    createCustomer();

            CustomerResponse expectedResponse =
                    createCustomerResponse();

            when(
                    customerRepository.existsByEmail(
                            EMAIL
                    )
            ).thenReturn(false);

            when(
                    customerRepository.existsByAccountId(
                            ACCOUNT_ID
                    )
            ).thenReturn(false);

            when(
                    customerMapper.toEntity(request)
            ).thenReturn(customer);

            when(
                    customerRepository.save(customer)
            ).thenReturn(customer);

            when(
                    customerMapper.toResponse(customer)
            ).thenReturn(expectedResponse);

            CustomerResponse actualResponse =
                    customerService.registerCustomer(
                            request
                    );

            assertNotNull(actualResponse);
            assertSame(
                    expectedResponse,
                    actualResponse
            );

            assertEquals(
                    CUSTOMER_ID,
                    actualResponse.getCustomerId()
            );

            assertEquals(
                    ACCOUNT_ID,
                    actualResponse.getAccountId()
            );

            assertEquals(
                    FULL_NAME,
                    actualResponse.getFullName()
            );

            assertEquals(
                    EMAIL,
                    actualResponse.getEmail()
            );

            assertEquals(
                    CONTACT_NUMBER,
                    actualResponse.getContactNumber()
            );

            assertEquals(
                    Role.CUSTOMER,
                    actualResponse.getRole()
            );

            verify(customerRepository)
                    .existsByEmail(EMAIL);

            verify(customerRepository)
                    .existsByAccountId(
                            ACCOUNT_ID
                    );

            verify(customerMapper)
                    .toEntity(request);

            verify(customerRepository)
                    .save(customer);

            verify(customerMapper)
                    .toResponse(customer);
        }

        @Test
        @DisplayName(
                "should normalize email before duplicate check and mapping"
        )
        void shouldNormalizeEmail() {

            CustomerRegistrationRequest request =
                    createRegistrationRequest(
                            "  CUSTOMER.TEST@EXAMPLE.COM  "
                    );

            Customer customer =
                    createCustomer();

            CustomerResponse response =
                    createCustomerResponse();

            when(
                    customerRepository.existsByEmail(
                            EMAIL
                    )
            ).thenReturn(false);

            when(
                    customerRepository.existsByAccountId(
                            ACCOUNT_ID
                    )
            ).thenReturn(false);

            /*
             * CustomerServiceImp changes request.email to its
             * normalized value before invoking CustomerMapper.
             */
            when(
                    customerMapper.toEntity(request)
            ).thenReturn(customer);

            when(
                    customerRepository.save(customer)
            ).thenReturn(customer);

            when(
                    customerMapper.toResponse(customer)
            ).thenReturn(response);

            customerService.registerCustomer(request);

            assertEquals(
                    EMAIL,
                    request.getEmail()
            );

            verify(customerRepository)
                    .existsByEmail(EMAIL);

            verify(customerMapper)
                    .toEntity(request);
        }

        @Test
        @DisplayName(
                "should reject duplicate email"
        )
        void shouldRejectDuplicateEmail() {

            CustomerRegistrationRequest request =
                    createRegistrationRequest(
                            EMAIL
                    );

            when(
                    customerRepository.existsByEmail(
                            EMAIL
                    )
            ).thenReturn(true);

            CustomerAlreadyExistsException exception =
                    assertThrows(
                            CustomerAlreadyExistsException.class,
                            () ->
                                    customerService
                                            .registerCustomer(
                                                    request
                                            )
                    );

            assertEquals(
                    "Email is already registered",
                    exception.getMessage()
            );

            verify(customerRepository)
                    .existsByEmail(EMAIL);

            verify(
                    customerRepository,
                    never()
            ).existsByAccountId(
                    any(Long.class)
            );

            verify(
                    customerRepository,
                    never()
            ).save(any(Customer.class));

            verifyNoInteractions(customerMapper);
        }

        @Test
        @DisplayName(
                "should reject duplicate account profile"
        )
        void shouldRejectDuplicateAccountId() {

            CustomerRegistrationRequest request =
                    createRegistrationRequest(
                            EMAIL
                    );

            when(
                    customerRepository.existsByEmail(
                            EMAIL
                    )
            ).thenReturn(false);

            when(
                    customerRepository.existsByAccountId(
                            ACCOUNT_ID
                    )
            ).thenReturn(true);

            CustomerAlreadyExistsException exception =
                    assertThrows(
                            CustomerAlreadyExistsException.class,
                            () ->
                                    customerService
                                            .registerCustomer(
                                                    request
                                            )
                    );

            assertEquals(
                    "A customer profile already exists for this account",
                    exception.getMessage()
            );

            verify(customerRepository)
                    .existsByEmail(EMAIL);

            verify(customerRepository)
                    .existsByAccountId(
                            ACCOUNT_ID
                    );

            verify(
                    customerRepository,
                    never()
            ).save(any(Customer.class));

            verifyNoInteractions(customerMapper);
        }

        @Test
        @DisplayName(
                "should pass mapped entity to repository"
        )
        void shouldSaveMappedCustomerEntity() {

            CustomerRegistrationRequest request =
                    createRegistrationRequest(
                            EMAIL
                    );

            Customer mappedCustomer =
                    createCustomer();

            Customer savedCustomer =
                    createCustomer();

            savedCustomer.setCustomerId(
                    CUSTOMER_ID
            );

            when(
                    customerRepository.existsByEmail(
                            EMAIL
                    )
            ).thenReturn(false);

            when(
                    customerRepository.existsByAccountId(
                            ACCOUNT_ID
                    )
            ).thenReturn(false);

            when(
                    customerMapper.toEntity(request)
            ).thenReturn(mappedCustomer);

            when(
                    customerRepository.save(
                            mappedCustomer
                    )
            ).thenReturn(savedCustomer);

            when(
                    customerMapper.toResponse(
                            savedCustomer
                    )
            ).thenReturn(
                    createCustomerResponse()
            );

            customerService.registerCustomer(request);

            ArgumentCaptor<Customer>
                    customerCaptor =
                    ArgumentCaptor.forClass(
                            Customer.class
                    );

            verify(customerRepository)
                    .save(
                            customerCaptor.capture()
                    );

            assertSame(
                    mappedCustomer,
                    customerCaptor.getValue()
            );

            verify(customerMapper)
                    .toResponse(savedCustomer);
        }
    }

    @Nested
    @DisplayName("Get customer by ID")
    class GetCustomerByIdTests {

        @Test
        @DisplayName(
                "should return customer when ID exists"
        )
        void shouldReturnCustomerById() {

            Customer customer =
                    createCustomer();

            CustomerResponse expectedResponse =
                    createCustomerResponse();

            when(
                    customerRepository.findById(
                            CUSTOMER_ID
                    )
            ).thenReturn(
                    Optional.of(customer)
            );

            when(
                    customerMapper.toResponse(customer)
            ).thenReturn(expectedResponse);

            CustomerResponse actualResponse =
                    customerService.getCustomerById(
                            CUSTOMER_ID
                    );

            assertSame(
                    expectedResponse,
                    actualResponse
            );

            verify(customerRepository)
                    .findById(CUSTOMER_ID);

            verify(customerMapper)
                    .toResponse(customer);
        }

        @Test
        @DisplayName(
                "should throw when customer ID does not exist"
        )
        void shouldThrowWhenCustomerIdNotFound() {

            when(
                    customerRepository.findById(
                            CUSTOMER_ID
                    )
            ).thenReturn(Optional.empty());

            CustomerNotFoundException exception =
                    assertThrows(
                            CustomerNotFoundException.class,
                            () ->
                                    customerService
                                            .getCustomerById(
                                                    CUSTOMER_ID
                                            )
                    );

            assertEquals(
                    "Customer not found with ID: "
                            + CUSTOMER_ID,
                    exception.getMessage()
            );

            verify(customerRepository)
                    .findById(CUSTOMER_ID);

            verifyNoInteractions(customerMapper);
        }
    }

    @Nested
    @DisplayName("Get customer by account ID")
    class GetCustomerByAccountIdTests {

        @Test
        @DisplayName(
                "should return customer when account ID exists"
        )
        void shouldReturnCustomerByAccountId() {

            Customer customer =
                    createCustomer();

            CustomerResponse expectedResponse =
                    createCustomerResponse();

            when(
                    customerRepository.findByAccountId(
                            ACCOUNT_ID
                    )
            ).thenReturn(
                    Optional.of(customer)
            );

            when(
                    customerMapper.toResponse(customer)
            ).thenReturn(expectedResponse);

            CustomerResponse actualResponse =
                    customerService
                            .getCustomerByAccountId(
                                    ACCOUNT_ID
                            );

            assertSame(
                    expectedResponse,
                    actualResponse
            );

            assertEquals(
                    ACCOUNT_ID,
                    actualResponse.getAccountId()
            );

            verify(customerRepository)
                    .findByAccountId(
                            ACCOUNT_ID
                    );

            verify(customerMapper)
                    .toResponse(customer);
        }

        @Test
        @DisplayName(
                "should throw when account profile does not exist"
        )
        void shouldThrowWhenAccountIdNotFound() {

            when(
                    customerRepository.findByAccountId(
                            ACCOUNT_ID
                    )
            ).thenReturn(Optional.empty());

            CustomerNotFoundException exception =
                    assertThrows(
                            CustomerNotFoundException.class,
                            () ->
                                    customerService
                                            .getCustomerByAccountId(
                                                    ACCOUNT_ID
                                            )
                    );

            assertEquals(
                    "Customer profile not found for account ID: "
                            + ACCOUNT_ID,
                    exception.getMessage()
            );

            verifyNoInteractions(customerMapper);
        }
    }

    @Nested
    @DisplayName("Account profile existence")
    class ExistsByAccountIdTests {

        @Test
        @DisplayName(
                "should return true when account profile exists"
        )
        void shouldReturnTrueWhenAccountExists() {

            when(
                    customerRepository.existsByAccountId(
                            ACCOUNT_ID
                    )
            ).thenReturn(true);

            boolean exists =
                    customerService.existsByAccountId(
                            ACCOUNT_ID
                    );

            assertTrue(exists);

            verify(customerRepository)
                    .existsByAccountId(
                            ACCOUNT_ID
                    );
        }

        @Test
        @DisplayName(
                "should return false when account profile does not exist"
        )
        void shouldReturnFalseWhenAccountDoesNotExist() {

            when(
                    customerRepository.existsByAccountId(
                            ACCOUNT_ID
                    )
            ).thenReturn(false);

            boolean exists =
                    customerService.existsByAccountId(
                            ACCOUNT_ID
                    );

            assertFalse(exists);
        }
    }

    @Nested
    @DisplayName("Update authenticated profile")
    class UpdateMyProfileTests {

        @Test
        @DisplayName(
                "should update name and contact number"
        )
        void shouldUpdateMyProfile() {

            Customer existingCustomer =
                    createCustomer();

            UpdateCustomerProfileRequest request =
                    UpdateCustomerProfileRequest.builder()
                            .fullName(
                                    "  Updated Customer  "
                            )
                            .contactNumber(
                                    "  9988776655  "
                            )
                            .build();

            CustomerResponse expectedResponse =
                    CustomerResponse.builder()
                            .customerId(CUSTOMER_ID)
                            .accountId(ACCOUNT_ID)
                            .fullName(
                                    "Updated Customer"
                            )
                            .email(EMAIL)
                            .contactNumber(
                                    "9988776655"
                            )
                            .role(Role.CUSTOMER)
                            .build();

            when(
                    customerRepository.findByAccountId(
                            ACCOUNT_ID
                    )
            ).thenReturn(
                    Optional.of(existingCustomer)
            );

            when(
                    customerRepository.save(
                            existingCustomer
                    )
            ).thenReturn(existingCustomer);

            when(
                    customerMapper.toResponse(
                            existingCustomer
                    )
            ).thenReturn(expectedResponse);

            CustomerResponse actualResponse =
                    customerService.updateMyProfile(
                            ACCOUNT_ID,
                            request
                    );

            assertSame(
                    expectedResponse,
                    actualResponse
            );

            assertEquals(
                    "Updated Customer",
                    existingCustomer.getFullName()
            );

            assertEquals(
                    "9988776655",
                    existingCustomer.getContactNumber()
            );

            /*
             * These immutable identity fields are not changed
             * by updateMyProfile().
             */
            assertEquals(
                    ACCOUNT_ID,
                    existingCustomer.getAccountId()
            );

            assertEquals(
                    EMAIL,
                    existingCustomer.getEmail()
            );

            assertEquals(
                    Role.CUSTOMER,
                    existingCustomer.getRole()
            );

            verify(customerRepository)
                    .save(existingCustomer);

            verify(customerMapper)
                    .toResponse(existingCustomer);
        }

        @Test
        @DisplayName(
                "should throw when authenticated account has no profile"
        )
        void shouldThrowWhenProfileDoesNotExist() {

            UpdateCustomerProfileRequest request =
                    UpdateCustomerProfileRequest.builder()
                            .fullName(
                                    "Updated Customer"
                            )
                            .contactNumber(
                                    "9988776655"
                            )
                            .build();

            when(
                    customerRepository.findByAccountId(
                            ACCOUNT_ID
                    )
            ).thenReturn(Optional.empty());

            CustomerNotFoundException exception =
                    assertThrows(
                            CustomerNotFoundException.class,
                            () ->
                                    customerService
                                            .updateMyProfile(
                                                    ACCOUNT_ID,
                                                    request
                                            )
                    );

            assertEquals(
                    "Customer profile not found for the authenticated account",
                    exception.getMessage()
            );

            verify(
                    customerRepository,
                    never()
            ).save(any(Customer.class));

            verifyNoInteractions(customerMapper);
        }
    }

    @Nested
    @DisplayName("Get all customers")
    class GetAllCustomersTests {

        @Test
        @DisplayName(
                "should map and return all customers"
        )
        void shouldReturnAllCustomers() {

            Customer customerOne =
                    createCustomer();

            Customer customerTwo =
                    Customer.builder()
                            .customerId(8L)
                            .accountId(14L)
                            .fullName("Test Owner")
                            .email(
                                    "owner.test@example.com"
                            )
                            .contactNumber(
                                    "9876543211"
                            )
                            .role(Role.OWNER)
                            .build();

            CustomerResponse responseOne =
                    createCustomerResponse();

            CustomerResponse responseTwo =
                    CustomerResponse.builder()
                            .customerId(8L)
                            .accountId(14L)
                            .fullName("Test Owner")
                            .email(
                                    "owner.test@example.com"
                            )
                            .contactNumber(
                                    "9876543211"
                            )
                            .role(Role.OWNER)
                            .build();

            when(
                    customerRepository.findAll()
            ).thenReturn(
                    List.of(
                            customerOne,
                            customerTwo
                    )
            );

            when(
                    customerMapper.toResponse(
                            customerOne
                    )
            ).thenReturn(responseOne);

            when(
                    customerMapper.toResponse(
                            customerTwo
                    )
            ).thenReturn(responseTwo);

            List<CustomerResponse> responses =
                    customerService.getAllCustomers();

            assertEquals(
                    2,
                    responses.size()
            );

            assertSame(
                    responseOne,
                    responses.get(0)
            );

            assertSame(
                    responseTwo,
                    responses.get(1)
            );

            assertEquals(
                    Role.CUSTOMER,
                    responses.get(0).getRole()
            );

            assertEquals(
                    Role.OWNER,
                    responses.get(1).getRole()
            );

            verify(customerRepository)
                    .findAll();

            verify(customerMapper)
                    .toResponse(customerOne);

            verify(customerMapper)
                    .toResponse(customerTwo);
        }

        @Test
        @DisplayName(
                "should return empty list when no customers exist"
        )
        void shouldReturnEmptyCustomerList() {

            when(
                    customerRepository.findAll()
            ).thenReturn(List.of());

            List<CustomerResponse> responses =
                    customerService.getAllCustomers();

            assertNotNull(responses);
            assertTrue(responses.isEmpty());

            verifyNoInteractions(customerMapper);
        }
    }

    private CustomerRegistrationRequest
            createRegistrationRequest(
                    String email) {

        return CustomerRegistrationRequest.builder()
                .accountId(ACCOUNT_ID)
                .fullName(FULL_NAME)
                .email(email)
                .role(Role.CUSTOMER)
                .contactNumber(CONTACT_NUMBER)
                .build();
    }

    private Customer createCustomer() {

        return Customer.builder()
                .customerId(CUSTOMER_ID)
                .accountId(ACCOUNT_ID)
                .fullName(FULL_NAME)
                .email(EMAIL)
                .contactNumber(CONTACT_NUMBER)
                .role(Role.CUSTOMER)
                .build();
    }

    private CustomerResponse createCustomerResponse() {

        return CustomerResponse.builder()
                .customerId(CUSTOMER_ID)
                .accountId(ACCOUNT_ID)
                .fullName(FULL_NAME)
                .email(EMAIL)
                .contactNumber(CONTACT_NUMBER)
                .role(Role.CUSTOMER)
                .build();
    }
}
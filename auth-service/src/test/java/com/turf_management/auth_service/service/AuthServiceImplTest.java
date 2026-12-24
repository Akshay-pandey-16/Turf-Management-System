package com.turf_management.auth_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.turf_management.auth_service.client.CustomerClient;
import com.turf_management.auth_service.dto.CommonRegisterRequest;
import com.turf_management.auth_service.dto.CommonRegisterResponse;
import com.turf_management.auth_service.dto.auth.AuthResponse;
import com.turf_management.auth_service.dto.auth.LoginRequest;
import com.turf_management.auth_service.dto.customer.CustomerRegistrationRequest;
import com.turf_management.auth_service.dto.customer.CustomerResponse;
import com.turf_management.auth_service.entity.Account;
import com.turf_management.auth_service.entity.Role;
import com.turf_management.auth_service.exception.DuplicateUsernameException;
import com.turf_management.auth_service.exception.InvalidCredentialsException;
import com.turf_management.auth_service.repository.AccountRepository;
import com.turf_management.auth_service.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final Long ACCOUNT_ID = 13L;
    private static final Long CUSTOMER_ID = 7L;

    private static final String CUSTOMER_EMAIL =
            "customer.test@example.com";

    private static final String OWNER_EMAIL =
            "owner.test@example.com";

    private static final String RAW_PASSWORD =
            "Password123";

    private static final String ENCODED_PASSWORD =
            "$2a$10$encodedPasswordHash";

    private static final String JWT_TOKEN =
            "test.jwt.token";

    @Mock
    private CustomerClient customerClient;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private Authentication authentication;

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {

        authService = new AuthServiceImpl(
                customerClient,
                accountRepository,
                passwordEncoder,
                authenticationManager,
                jwtService
        );
    }

    @Nested
    @DisplayName("Customer registration")
    class CustomerRegistrationTests {

        @Test
        @DisplayName(
                "should register customer and create customer profile"
        )
        void shouldRegisterCustomerSuccessfully() {

            CommonRegisterRequest request =
                    createRegistrationRequest(
                            CUSTOMER_EMAIL
                    );

            configureSuccessfulRegistration(
                    CUSTOMER_EMAIL,
                    Role.CUSTOMER
            );

            CommonRegisterResponse response =
                    authService.registerCustomer(
                            request
                    );

            assertNotNull(response);
            assertEquals(
                    ACCOUNT_ID,
                    response.getAccountId()
            );
            assertEquals(
                    CUSTOMER_ID,
                    response.getCustomerId()
            );
            assertEquals(
                    "Test User",
                    response.getFullName()
            );
            assertEquals(
                    CUSTOMER_EMAIL,
                    response.getEmail()
            );
            assertEquals(
                    "9876543210",
                    response.getContactNumber()
            );
            assertEquals(
                    Role.CUSTOMER.name(),
                    response.getRole()
            );
            assertEquals(
                    "Customer registered successfully",
                    response.getMessage()
            );

            verify(accountRepository)
                    .existsByEmail(
                            CUSTOMER_EMAIL
                    );

            verify(passwordEncoder)
                    .encode(RAW_PASSWORD);

            verify(accountRepository)
                    .save(any(Account.class));

            verify(customerClient)
                    .createCustomerProfile(
                            any(
                                    CustomerRegistrationRequest.class
                            )
                    );
        }

        @Test
        @DisplayName(
                "should save customer account with encoded password and CUSTOMER role"
        )
        void shouldSaveCustomerWithEncodedPassword() {

            CommonRegisterRequest request =
                    createRegistrationRequest(
                            CUSTOMER_EMAIL
                    );

            configureSuccessfulRegistration(
                    CUSTOMER_EMAIL,
                    Role.CUSTOMER
            );

            authService.registerCustomer(request);

            ArgumentCaptor<Account> accountCaptor =
                    ArgumentCaptor.forClass(
                            Account.class
                    );

            verify(accountRepository)
                    .save(accountCaptor.capture());

            Account capturedAccount =
                    accountCaptor.getValue();

            assertEquals(
                    CUSTOMER_EMAIL,
                    capturedAccount.getEmail()
            );
            assertEquals(
                    ENCODED_PASSWORD,
                    capturedAccount.getPasswordHash()
            );
            assertEquals(
                    Role.CUSTOMER,
                    capturedAccount.getRole()
            );

            /*
             * The account is initially disabled before
             * Customer Service creates the profile.
             *
             * By the time the service method returns, the same
             * managed entity has been enabled.
             */
            assertTrue(capturedAccount.isEnabled());
        }

        @Test
        @DisplayName(
                "should pass generated account ID and CUSTOMER role to Customer Service"
        )
        void shouldCreateCustomerProfile() {

            CommonRegisterRequest request =
                    createRegistrationRequest(
                            CUSTOMER_EMAIL
                    );

            configureSuccessfulRegistration(
                    CUSTOMER_EMAIL,
                    Role.CUSTOMER
            );

            authService.registerCustomer(request);

            ArgumentCaptor<CustomerRegistrationRequest>
                    profileCaptor =
                    ArgumentCaptor.forClass(
                            CustomerRegistrationRequest.class
                    );

            verify(customerClient)
                    .createCustomerProfile(
                            profileCaptor.capture()
                    );

            CustomerRegistrationRequest profileRequest =
                    profileCaptor.getValue();

            assertEquals(
                    ACCOUNT_ID,
                    profileRequest.getAccountId()
            );
            assertEquals(
                    CUSTOMER_EMAIL,
                    profileRequest.getEmail()
            );
            assertEquals(
                    "Test User",
                    profileRequest.getFullName()
            );
            assertEquals(
                    "9876543210",
                    profileRequest.getContactNumber()
            );
            assertEquals(
                    Role.CUSTOMER,
                    profileRequest.getRole()
            );
        }

        @Test
        @DisplayName(
                "should reject duplicate customer email"
        )
        void shouldRejectDuplicateCustomerEmail() {

            CommonRegisterRequest request =
                    createRegistrationRequest(
                            CUSTOMER_EMAIL
                    );

            when(accountRepository.existsByEmail(
                    CUSTOMER_EMAIL
            )).thenReturn(true);

            DuplicateUsernameException exception =
                    assertThrows(
                            DuplicateUsernameException.class,
                            () ->
                                    authService
                                            .registerCustomer(
                                                    request
                                            )
                    );

            assertEquals(
                    "An account with this EmailId already exists",
                    exception.getMessage()
            );

            verify(accountRepository)
                    .existsByEmail(
                            CUSTOMER_EMAIL
                    );

            verifyNoInteractions(passwordEncoder);
            verify(customerClient, never())
                    .createCustomerProfile(any());

            verify(accountRepository, never())
                    .save(any(Account.class));
        }

        @Test
        @DisplayName(
                "should trim customer email before duplicate check and persistence"
        )
        void shouldTrimCustomerEmail() {

            CommonRegisterRequest request =
                    createRegistrationRequest(
                            "  " + CUSTOMER_EMAIL + "  "
                    );

            configureSuccessfulRegistration(
                    CUSTOMER_EMAIL,
                    Role.CUSTOMER
            );

            authService.registerCustomer(request);

            verify(accountRepository)
                    .existsByEmail(
                            CUSTOMER_EMAIL
                    );

            ArgumentCaptor<Account> accountCaptor =
                    ArgumentCaptor.forClass(
                            Account.class
                    );

            verify(accountRepository)
                    .save(accountCaptor.capture());

            assertEquals(
                    CUSTOMER_EMAIL,
                    accountCaptor
                            .getValue()
                            .getEmail()
            );
        }
    }

    @Nested
    @DisplayName("Owner registration")
    class OwnerRegistrationTests {

        @Test
        @DisplayName(
                "should register owner with OWNER role"
        )
        void shouldRegisterOwnerSuccessfully() {

            CommonRegisterRequest request =
                    createRegistrationRequest(
                            OWNER_EMAIL
                    );

            configureSuccessfulRegistration(
                    OWNER_EMAIL,
                    Role.OWNER
            );

            CommonRegisterResponse response =
                    authService.registerOwner(request);

            assertNotNull(response);
            assertEquals(
                    ACCOUNT_ID,
                    response.getAccountId()
            );
            assertEquals(
                    CUSTOMER_ID,
                    response.getCustomerId()
            );
            assertEquals(
                    Role.OWNER.name(),
                    response.getRole()
            );
            assertEquals(
                    "Turf owner registered successfully",
                    response.getMessage()
            );

            ArgumentCaptor<Account> accountCaptor =
                    ArgumentCaptor.forClass(
                            Account.class
                    );

            verify(accountRepository)
                    .save(accountCaptor.capture());

            assertEquals(
                    Role.OWNER,
                    accountCaptor.getValue().getRole()
            );
            assertTrue(
                    accountCaptor.getValue().isEnabled()
            );
        }

        @Test
        @DisplayName(
                "should send OWNER role to Customer Service"
        )
        void shouldSendOwnerProfileRole() {

            CommonRegisterRequest request =
                    createRegistrationRequest(
                            OWNER_EMAIL
                    );

            configureSuccessfulRegistration(
                    OWNER_EMAIL,
                    Role.OWNER
            );

            authService.registerOwner(request);

            ArgumentCaptor<CustomerRegistrationRequest>
                    profileCaptor =
                    ArgumentCaptor.forClass(
                            CustomerRegistrationRequest.class
                    );

            verify(customerClient)
                    .createCustomerProfile(
                            profileCaptor.capture()
                    );

            assertEquals(
                    Role.OWNER,
                    profileCaptor
                            .getValue()
                            .getRole()
            );
        }
    }

    @Nested
    @DisplayName("Registration failure handling")
    class RegistrationFailureTests {

        @Test
        @DisplayName(
                "should propagate Customer Service failure"
        )
        void shouldPropagateCustomerServiceFailure() {

            CommonRegisterRequest request =
                    createRegistrationRequest(
                            CUSTOMER_EMAIL
                    );

            when(accountRepository.existsByEmail(
                    CUSTOMER_EMAIL
            )).thenReturn(false);

            when(passwordEncoder.encode(
                    RAW_PASSWORD
            )).thenReturn(ENCODED_PASSWORD);

            when(accountRepository.save(
                    any(Account.class)
            )).thenAnswer(invocation -> {

                Account account =
                        invocation.getArgument(0);

                account.setId(ACCOUNT_ID);

                return account;
            });

            when(customerClient.createCustomerProfile(
                    any(CustomerRegistrationRequest.class)
            )).thenThrow(
                    new RuntimeException(
                            "Customer Service unavailable"
                    )
            );

            RuntimeException exception =
                    assertThrows(
                            RuntimeException.class,
                            () ->
                                    authService
                                            .registerCustomer(
                                                    request
                                            )
                    );

            assertEquals(
                    "Customer Service unavailable",
                    exception.getMessage()
            );

            ArgumentCaptor<Account> accountCaptor =
                    ArgumentCaptor.forClass(
                            Account.class
                    );

            verify(accountRepository)
                    .save(accountCaptor.capture());

            /*
             * Customer profile creation failed, so the service
             * never executed savedAccount.setEnabled(true).
             */
            assertFalse(
                    accountCaptor
                            .getValue()
                            .isEnabled()
            );
        }
    }

    @Nested
    @DisplayName("Login")
    class LoginTests {

        @Test
        @DisplayName(
                "should authenticate and return JWT for valid credentials"
        )
        void shouldLoginSuccessfully() {

            LoginRequest request =
                    createLoginRequest(
                            "  " + CUSTOMER_EMAIL + "  ",
                            RAW_PASSWORD
                    );

            Account account =
                    createAccount(
                            ACCOUNT_ID,
                            CUSTOMER_EMAIL,
                            Role.CUSTOMER,
                            true
                    );

            when(authenticationManager.authenticate(
                    any(
                            UsernamePasswordAuthenticationToken.class
                    )
            )).thenReturn(authentication);

            when(accountRepository.findByEmail(
                    CUSTOMER_EMAIL
            )).thenReturn(Optional.of(account));

            when(jwtService.generateToken(account))
                    .thenReturn(JWT_TOKEN);

            AuthResponse response =
                    authService.login(request);

            assertNotNull(response);
            assertEquals(
                    JWT_TOKEN,
                    response.getToken()
            );
            assertEquals(
                    CUSTOMER_EMAIL,
                    response.getEmail()
            );
            assertEquals(
                    Role.CUSTOMER.name(),
                    response.getRole()
            );

            ArgumentCaptor<UsernamePasswordAuthenticationToken>
                    authenticationCaptor =
                    ArgumentCaptor.forClass(
                            UsernamePasswordAuthenticationToken.class
                    );

            verify(authenticationManager)
                    .authenticate(
                            authenticationCaptor.capture()
                    );

            UsernamePasswordAuthenticationToken token =
                    authenticationCaptor.getValue();

            assertEquals(
                    CUSTOMER_EMAIL,
                    token.getPrincipal()
            );
            assertEquals(
                    RAW_PASSWORD,
                    token.getCredentials()
            );

            verify(accountRepository)
                    .findByEmail(CUSTOMER_EMAIL);

            verify(jwtService)
                    .generateToken(account);
        }

        @Test
        @DisplayName(
                "should throw InvalidCredentialsException for wrong password"
        )
        void shouldRejectBadCredentials() {

            LoginRequest request =
                    createLoginRequest(
                            CUSTOMER_EMAIL,
                            "WrongPassword"
                    );

            when(authenticationManager.authenticate(
                    any(
                            UsernamePasswordAuthenticationToken.class
                    )
            )).thenThrow(
                    new BadCredentialsException(
                            "Bad credentials"
                    )
            );

            InvalidCredentialsException exception =
                    assertThrows(
                            InvalidCredentialsException.class,
                            () -> authService.login(request)
                    );

            assertEquals(
                    "Invalid emailId or password",
                    exception.getMessage()
            );

            verify(accountRepository, never())
                    .findByEmail(any());

            verify(jwtService, never())
                    .generateToken(any());
        }

        @Test
        @DisplayName(
                "should reject disabled account"
        )
        void shouldRejectDisabledAccount() {

            LoginRequest request =
                    createLoginRequest(
                            CUSTOMER_EMAIL,
                            RAW_PASSWORD
                    );

            when(authenticationManager.authenticate(
                    any(
                            UsernamePasswordAuthenticationToken.class
                    )
            )).thenThrow(
                    new DisabledException(
                            "Account disabled"
                    )
            );

            InvalidCredentialsException exception =
                    assertThrows(
                            InvalidCredentialsException.class,
                            () -> authService.login(request)
                    );

            assertEquals(
                    "Account is disabled",
                    exception.getMessage()
            );

            verify(accountRepository, never())
                    .findByEmail(any());

            verify(jwtService, never())
                    .generateToken(any());
        }

        @Test
        @DisplayName(
                "should reject login when account disappears after authentication"
        )
        void shouldRejectWhenAccountCannotBeFound() {

            LoginRequest request =
                    createLoginRequest(
                            CUSTOMER_EMAIL,
                            RAW_PASSWORD
                    );

            when(authenticationManager.authenticate(
                    any(
                            UsernamePasswordAuthenticationToken.class
                    )
            )).thenReturn(authentication);

            when(accountRepository.findByEmail(
                    CUSTOMER_EMAIL
            )).thenReturn(Optional.empty());

            InvalidCredentialsException exception =
                    assertThrows(
                            InvalidCredentialsException.class,
                            () -> authService.login(request)
                    );

            assertEquals(
                    "Invalid emailId or password",
                    exception.getMessage()
            );

            verify(jwtService, never())
                    .generateToken(any());
        }

        @Test
        @DisplayName(
                "should return owner role during owner login"
        )
        void shouldReturnOwnerRole() {

            LoginRequest request =
                    createLoginRequest(
                            OWNER_EMAIL,
                            RAW_PASSWORD
                    );

            Account account =
                    createAccount(
                            ACCOUNT_ID,
                            OWNER_EMAIL,
                            Role.OWNER,
                            true
                    );

            when(authenticationManager.authenticate(
                    any(
                            UsernamePasswordAuthenticationToken.class
                    )
            )).thenReturn(authentication);

            when(accountRepository.findByEmail(
                    OWNER_EMAIL
            )).thenReturn(Optional.of(account));

            when(jwtService.generateToken(account))
                    .thenReturn(JWT_TOKEN);

            AuthResponse response =
                    authService.login(request);

            assertEquals(
                    Role.OWNER.name(),
                    response.getRole()
            );
        }
    }

    private CommonRegisterRequest
            createRegistrationRequest(
                    String email) {

        return CommonRegisterRequest.builder()
                .fullName("Test User")
                .email(email)
                .password(RAW_PASSWORD)
                .contactNumber("9876543210")
                .build();
    }

    private LoginRequest createLoginRequest(
            String email,
            String password) {

        return LoginRequest.builder()
                .email(email)
                .password(password)
                .build();
    }

    private Account createAccount(
            Long id,
            String email,
            Role role,
            boolean enabled) {

        return Account.builder()
                .id(id)
                .email(email)
                .passwordHash(ENCODED_PASSWORD)
                .role(role)
                .enabled(enabled)
                .build();
    }

    private void configureSuccessfulRegistration(
            String email,
            Role role) {

        when(accountRepository.existsByEmail(email))
                .thenReturn(false);

        when(passwordEncoder.encode(RAW_PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        /*
         * Simulates MySQL generating the account ID.
         */
        when(accountRepository.save(
                any(Account.class)
        )).thenAnswer(invocation -> {

            Account account =
                    invocation.getArgument(0);

            account.setId(ACCOUNT_ID);

            return account;
        });

        CustomerResponse customerResponse =
                CustomerResponse.builder()
                        .customerId(CUSTOMER_ID)
                        .accountId(ACCOUNT_ID)
                        .fullName("Test User")
                        .email(email)
                        .contactNumber("9876543210")
    
                        .build();

        when(customerClient.createCustomerProfile(
                any(
                        CustomerRegistrationRequest.class
                )
        )).thenReturn(customerResponse);
    }
}
package com.turf_management.auth_service.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.security.test.web.servlet
        .request.SecurityMockMvcRequestPostProcessors.jwt;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.content;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.jsonPath;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.turf_management.auth_service.dto.CommonRegisterRequest;
import com.turf_management.auth_service.dto.CommonRegisterResponse;
import com.turf_management.auth_service.dto.auth.AuthResponse;
import com.turf_management.auth_service.dto.auth.LoginRequest;
import com.turf_management.auth_service.service.AuthService;

@WebMvcTest(AuthController.class)
@Import(AuthControllerTest.TestSecurityConfig.class)
class AuthControllerTest {

    private static final String CUSTOMER_EMAIL =
            "customer.test@example.com";

    private static final String OWNER_EMAIL =
            "owner.test@example.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    /*
     * Controller-test security only.
     *
     * This intentionally does not import the production SecurityConfig,
     * because the production configuration requires:
     *
     * - CustomUserDetailsService
     * - PasswordEncoder
     * - AuthenticationProvider
     * - JwtDecoder
     * - potentially database-backed beans
     *
     * Those dependencies belong in security integration tests, not in
     * an AuthController MVC slice test.
     */
    @TestConfiguration
    static class TestSecurityConfig {

        @Bean
        SecurityFilterChain testSecurityFilterChain(
                HttpSecurity http)
                throws Exception {

            http
                    .csrf(csrf ->
                            csrf.disable()
                    )

                    .httpBasic(httpBasic ->
                            httpBasic.disable()
                    )

                    .formLogin(formLogin ->
                            formLogin.disable()
                    )

                    .sessionManagement(session ->
                            session.sessionCreationPolicy(
                                    SessionCreationPolicy
                                            .STATELESS
                            )
                    )

                    .authorizeHttpRequests(authorize ->
                            authorize

                                    .requestMatchers(
                                            HttpMethod.POST,
                                            "/api/auth/customers/register",
                                            "/api/auth/owners/register",
                                            "/api/auth/login"
                                    )
                                    .permitAll()

                                    .requestMatchers(
                                            "/error"
                                    )
                                    .permitAll()

                                    .anyRequest()
                                    .authenticated()
                    );

            return http.build();
        }
    }

    @Nested
    @DisplayName("Customer registration")
    class CustomerRegistrationTests {

        @Test
        @DisplayName(
                "should return 201 when customer registration succeeds"
        )
        void shouldRegisterCustomerSuccessfully()
                throws Exception {

            CommonRegisterResponse serviceResponse =
                    CommonRegisterResponse.builder()
                            .customerId(7L)
                            .accountId(13L)
                            .fullName("Test Customer")
                            .email(CUSTOMER_EMAIL)
                            .contactNumber("9876543210")
                            .role("CUSTOMER")
                            .message(
                                    "Customer registered successfully"
                            )
                            .build();

            when(authService.registerCustomer(
                    any(CommonRegisterRequest.class)
            )).thenReturn(serviceResponse);

            mockMvc.perform(
                            post(
                                    "/api/auth/customers/register"
                            )
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content("""
                                            {
                                              "fullName": "Test Customer",
                                              "email": "customer.test@example.com",
                                              "password": "Password123",
                                              "contactNumber": "9876543210"
                                            }
                                            """)
                    )
                    .andExpect(
                            status().isCreated()
                    )
                    .andExpect(
                            content()
                                    .contentTypeCompatibleWith(
                                            MediaType.APPLICATION_JSON
                                    )
                    )
                    .andExpect(
                            jsonPath("$.customerId")
                                    .value(7)
                    )
                    .andExpect(
                            jsonPath("$.accountId")
                                    .value(13)
                    )
                    .andExpect(
                            jsonPath("$.fullName")
                                    .value("Test Customer")
                    )
                    .andExpect(
                            jsonPath("$.email")
                                    .value(CUSTOMER_EMAIL)
                    )
                    .andExpect(
                            jsonPath("$.contactNumber")
                                    .value("9876543210")
                    )
                    .andExpect(
                            jsonPath("$.role")
                                    .value("CUSTOMER")
                    )
                    .andExpect(
                            jsonPath("$.message")
                                    .value(
                                            "Customer registered successfully"
                                    )
                    );

            verify(authService)
                    .registerCustomer(
                            any(CommonRegisterRequest.class)
                    );
        }

        @Test
        @DisplayName(
                "should return 400 when customer body is empty"
        )
        void shouldRejectEmptyCustomerBody()
                throws Exception {

            mockMvc.perform(
                            post(
                                    "/api/auth/customers/register"
                            )
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content("{}")
                    )
                    .andExpect(
                            status().isBadRequest()
                    );

            verify(
                    authService,
                    never()
            ).registerCustomer(
                    any(CommonRegisterRequest.class)
            );
        }

        @Test
        @DisplayName(
                "should return 400 when customer email is invalid"
        )
        void shouldRejectInvalidCustomerEmail()
                throws Exception {

            mockMvc.perform(
                            post(
                                    "/api/auth/customers/register"
                            )
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content("""
                                            {
                                              "fullName": "Test Customer",
                                              "email": "invalid-email",
                                              "password": "Password123",
                                              "contactNumber": "9876543210"
                                            }
                                            """)
                    )
                    .andExpect(
                            status().isBadRequest()
                    );

            verify(
                    authService,
                    never()
            ).registerCustomer(
                    any(CommonRegisterRequest.class)
            );
        }

        @Test
        @DisplayName(
                "should return 400 when customer password is too short"
        )
        void shouldRejectShortCustomerPassword()
                throws Exception {

            mockMvc.perform(
                            post(
                                    "/api/auth/customers/register"
                            )
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content("""
                                            {
                                              "fullName": "Test Customer",
                                              "email": "customer.test@example.com",
                                              "password": "Pass123",
                                              "contactNumber": "9876543210"
                                            }
                                            """)
                    )
                    .andExpect(
                            status().isBadRequest()
                    );

            verify(
                    authService,
                    never()
            ).registerCustomer(
                    any(CommonRegisterRequest.class)
            );
        }

        @Test
        @DisplayName(
                "should return 400 when contact number is invalid"
        )
        void shouldRejectInvalidContactNumber()
                throws Exception {

            mockMvc.perform(
                            post(
                                    "/api/auth/customers/register"
                            )
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content("""
                                            {
                                              "fullName": "Test Customer",
                                              "email": "customer.test@example.com",
                                              "password": "Password123",
                                              "contactNumber": "123"
                                            }
                                            """)
                    )
                    .andExpect(
                            status().isBadRequest()
                    );

            verify(
                    authService,
                    never()
            ).registerCustomer(
                    any(CommonRegisterRequest.class)
            );
        }
    }

    @Nested
    @DisplayName("Owner registration")
    class OwnerRegistrationTests {

        @Test
        @DisplayName(
                "should return 201 when owner registration succeeds"
        )
        void shouldRegisterOwnerSuccessfully()
                throws Exception {

            CommonRegisterResponse serviceResponse =
                    CommonRegisterResponse.builder()
                            .customerId(8L)
                            .accountId(14L)
                            .fullName("Test Turf Owner")
                            .email(OWNER_EMAIL)
                            .contactNumber("9876543211")
                            .role("OWNER")
                            .message(
                                    "Turf owner registered successfully"
                            )
                            .build();

            when(authService.registerOwner(
                    any(CommonRegisterRequest.class)
            )).thenReturn(serviceResponse);

            mockMvc.perform(
                            post(
                                    "/api/auth/owners/register"
                            )
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content("""
                                            {
                                              "fullName": "Test Turf Owner",
                                              "email": "owner.test@example.com",
                                              "password": "Password123",
                                              "contactNumber": "9876543211"
                                            }
                                            """)
                    )
                    .andExpect(
                            status().isCreated()
                    )
                    .andExpect(
                            content()
                                    .contentTypeCompatibleWith(
                                            MediaType.APPLICATION_JSON
                                    )
                    )
                    .andExpect(
                            jsonPath("$.customerId")
                                    .value(8)
                    )
                    .andExpect(
                            jsonPath("$.accountId")
                                    .value(14)
                    )
                    .andExpect(
                            jsonPath("$.fullName")
                                    .value("Test Turf Owner")
                    )
                    .andExpect(
                            jsonPath("$.email")
                                    .value(OWNER_EMAIL)
                    )
                    .andExpect(
                            jsonPath("$.contactNumber")
                                    .value("9876543211")
                    )
                    .andExpect(
                            jsonPath("$.role")
                                    .value("OWNER")
                    )
                    .andExpect(
                            jsonPath("$.message")
                                    .value(
                                            "Turf owner registered successfully"
                                    )
                    );

            verify(authService)
                    .registerOwner(
                            any(CommonRegisterRequest.class)
                    );
        }

        @Test
        @DisplayName(
                "should return 400 when owner registration body is invalid"
        )
        void shouldRejectInvalidOwnerRequest()
                throws Exception {

            mockMvc.perform(
                            post(
                                    "/api/auth/owners/register"
                            )
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content("""
                                            {
                                              "fullName": "",
                                              "email": "invalid-email",
                                              "password": "",
                                              "contactNumber": "123"
                                            }
                                            """)
                    )
                    .andExpect(
                            status().isBadRequest()
                    );

            verify(
                    authService,
                    never()
            ).registerOwner(
                    any(CommonRegisterRequest.class)
            );
        }
    }

    @Nested
    @DisplayName("Login")
    class LoginTests {

        @Test
        @DisplayName(
                "should return 200 and JWT when credentials are valid"
        )
        void shouldLoginSuccessfully()
                throws Exception {

            AuthResponse serviceResponse =
                    AuthResponse.builder()
                            .token("test.jwt.token")
                            .email(CUSTOMER_EMAIL)
                            .role("CUSTOMER")
                            .build();

            when(authService.login(
                    any(LoginRequest.class)
            )).thenReturn(serviceResponse);

            mockMvc.perform(
                            post("/api/auth/login")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content("""
                                            {
                                              "email": "customer.test@example.com",
                                              "password": "Password123"
                                            }
                                            """)
                    )
                    .andExpect(
                            status().isOk()
                    )
                    .andExpect(
                            content()
                                    .contentTypeCompatibleWith(
                                            MediaType.APPLICATION_JSON
                                    )
                    )
                    .andExpect(
                            jsonPath("$.token")
                                    .value("test.jwt.token")
                    )
                    .andExpect(
                            jsonPath("$.email")
                                    .value(CUSTOMER_EMAIL)
                    )
                    .andExpect(
                            jsonPath("$.role")
                                    .value("CUSTOMER")
                    );

            verify(authService)
                    .login(any(LoginRequest.class));
        }

        @Test
        @DisplayName(
                "should return 400 when login email is empty"
        )
        void shouldRejectEmptyLoginEmail()
                throws Exception {

            mockMvc.perform(
                            post("/api/auth/login")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content("""
                                            {
                                              "email": "",
                                              "password": "Password123"
                                            }
                                            """)
                    )
                    .andExpect(
                            status().isBadRequest()
                    );

            verify(
                    authService,
                    never()
            ).login(any(LoginRequest.class));
        }

        @Test
        @DisplayName(
                "should return 400 when login password is empty"
        )
        void shouldRejectEmptyLoginPassword()
                throws Exception {

            mockMvc.perform(
                            post("/api/auth/login")
                                    .contentType(
                                            MediaType.APPLICATION_JSON
                                    )
                                    .content("""
                                            {
                                              "email": "customer.test@example.com",
                                              "password": ""
                                            }
                                            """)
                    )
                    .andExpect(
                            status().isBadRequest()
                    );

            verify(
                    authService,
                    never()
            ).login(any(LoginRequest.class));
        }
    }

    @Nested
    @DisplayName("Current account")
    class CurrentAccountTests {

        @Test
        @DisplayName(
                "should return claims from authenticated JWT"
        )
        void shouldReturnCurrentAccountClaims()
                throws Exception {

            mockMvc.perform(
                            get("/api/auth/me")
                                    .with(
                                            jwt().jwt(jwtBuilder ->
                                                    jwtBuilder
                                                            .subject(
                                                                    CUSTOMER_EMAIL
                                                            )
                                                            .claim(
                                                                    "accountId",
                                                                    13L
                                                            )
                                                            .claim(
                                                                    "role",
                                                                    "CUSTOMER"
                                                            )
                                            )
                                    )
                    )
                    .andExpect(
                            status().isOk()
                    )
                    .andExpect(
                            content()
                                    .contentTypeCompatibleWith(
                                            MediaType.APPLICATION_JSON
                                    )
                    )
                    .andExpect(
                            jsonPath("$.accountId")
                                    .value(13)
                    )
                    .andExpect(
                            jsonPath("$.username")
                                    .value(CUSTOMER_EMAIL)
                    )
                    .andExpect(
                            jsonPath("$.role")
                                    .value("CUSTOMER")
                    );
        }

    }
}
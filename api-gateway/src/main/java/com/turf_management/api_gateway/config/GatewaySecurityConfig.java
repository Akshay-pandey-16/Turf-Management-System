package com.turf_management.api_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

import com.turf_management.api_gateway.security.GatewayJwtAuthenticationConverter;

@Configuration
public class GatewaySecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            GatewayJwtAuthenticationConverter authenticationConverter) {

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)

                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)

                .authorizeExchange(authorize -> authorize

                        /*
                         * Public authentication endpoints.
                         */
                        .pathMatchers(
                                HttpMethod.POST,
                                "/api/auth/customers/register",
                                "/api/auth/owners/register",
                                "/api/auth/login"
                        )
                        .permitAll()

                        .pathMatchers(
                        		HttpMethod.GET,
                        		"/api/bookings/page"
                        		)
                        .permitAll()
                        /*
                         * Never expose internal service endpoints
                         * through the external Gateway.
                         */
                        .pathMatchers("/api/customers/internal/**",
                        		"/api/turfs/internal/**",
                        		        "/api/bookings/internal/**"
                        		
                        		)
                        .denyAll()
                        .pathMatchers(
                                HttpMethod.POST,
                                "/api/payments/webhooks/razorpay"
                        )
                        .permitAll()

                        /*
                         * All other requests require a valid JWT.
                         */
                        
                        .anyExchange()
                        .authenticated()
                )

                .oauth2ResourceServer(resourceServer ->
                        resourceServer.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        authenticationConverter
                                )
                        )
                )

                .build();
    }
}
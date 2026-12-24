package com.turf_management.turf_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

import com.turf_management.turf_service.filter.InternalServiceKeyFilter;
import com.turf_management.turf_service.security.RestAccessDeniedHandler;
import com.turf_management.turf_service.security.RestAuthenticationEntryPoint;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            InternalServiceKeyFilter internalServiceKeyFilter,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler)
            throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .httpBasic(httpBasic ->
                        httpBasic.disable()
                )

                .formLogin(formLogin ->
                        formLogin.disable()
                )

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(authorize -> authorize

                        /*
                         * InternalServiceKeyFilter protects these
                         * endpoints using X-Internal-Service-Key.
                         */
                        .requestMatchers(
                                "/api/turfs/internal/**"
                        )
                        .permitAll()

                        /*
                         * All external endpoints require a valid JWT.
                         * Management roles are checked using
                         * @PreAuthorize on controller methods.
                         */
                        .anyRequest()
                        .authenticated()
                )

                /*
                 * Validate the internal service key before
                 * bearer-token authentication runs.
                 */
                .addFilterBefore(
                        internalServiceKeyFilter,
                        BearerTokenAuthenticationFilter.class
                )

                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(
                                authenticationEntryPoint
                        )
                        .accessDeniedHandler(
                                accessDeniedHandler
                        )
                )

                .oauth2ResourceServer(resourceServer ->
                        resourceServer
                                .authenticationEntryPoint(
                                        authenticationEntryPoint
                                )
                                .accessDeniedHandler(
                                        accessDeniedHandler
                                )
                                .jwt(jwt ->
                                        jwt.jwtAuthenticationConverter(
                                                jwtAuthenticationConverter
                                        )
                                )
                );

        return http.build();
    }
}
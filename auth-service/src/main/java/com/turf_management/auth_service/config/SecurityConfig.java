package com.turf_management.auth_service.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import com.turf_management.auth_service.security.RestAccessDeniedHandler;
import com.turf_management.auth_service.security.RestAuthenticationEntryPoint;
import com.turf_management.auth_service.service.CustomUserDetailsService;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(
	        HttpSecurity http,
	        JwtAuthenticationConverter jwtAuthenticationConverter,
	        DaoAuthenticationProvider authenticationProvider,
	        RestAuthenticationEntryPoint authenticationEntryPoint,
	        RestAccessDeniedHandler accessDeniedHandler)
	        throws Exception {

	    http
	            .csrf(csrf -> csrf.disable())

	            .sessionManagement(session -> session
	                    .sessionCreationPolicy(
	                            SessionCreationPolicy.STATELESS
	                    )
	            )

	            .authenticationProvider(authenticationProvider)

	            .authorizeHttpRequests(auth -> auth
	                    .requestMatchers(
	                            HttpMethod.POST,
	                            "/api/auth/customers/register",
	                            "/api/auth/owners/register",
	                            "/api/auth/login"
	                    )
	                    .permitAll()

	                    .anyRequest()
	                    .authenticated()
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
    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            String role = jwt.getClaimAsString("role");

            if (role == null || role.isBlank()) {
                return List.of();
            }

            return List.of(
                    new SimpleGrantedAuthority(
                            "ROLE_" + role
                    )
            );
        });

        converter.setPrincipalClaimName("sub");

        return converter;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration)
            throws Exception {

        return authenticationConfiguration
                .getAuthenticationManager();
    }
}
package com.turf_management.auth_service.config;

import org.springframework.context.annotation.Bean;

import feign.RequestInterceptor;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CustomerClientConfig {

    private static final String INTERNAL_SERVICE_KEY_HEADER =
            "X-Internal-Service-Key";

    private final InternalServiceProperties properties;

    @Bean
    public RequestInterceptor
            internalServiceKeyInterceptor() {

        return requestTemplate -> {

            String key = properties.getKey();

            if (key == null || key.isBlank()) {
                throw new IllegalStateException(
                        "internal.service.key is not configured in Auth Service"
                );
            }

            requestTemplate.header(
                    INTERNAL_SERVICE_KEY_HEADER,
                    key
            );
        };
    }
}
package com.turf_management.booking_service.config;

import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;

import com.turf_management.booking_service.filter.CorrelationIdFilter;

import feign.RequestInterceptor;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InternalFeignConfig {

    private static final String INTERNAL_KEY_HEADER =
            "X-Internal-Service-Key";

    private final InternalServiceProperties properties;

    @Bean
    public RequestInterceptor internalServiceKeyInterceptor() {

        return requestTemplate -> {

            /*
             * Add the internal key to every outgoing Feign call.
             */
            String key = properties.getKey();

            if (key == null || key.isBlank()) {
                throw new IllegalStateException(
                        "Internal service key is not configured"
                );
            }

            requestTemplate.header(
                    INTERNAL_KEY_HEADER,
                    key
            );

            /*
             * Propagate the correlation ID from the incoming
             * HTTP request to downstream services.
             */
            String correlationId =
                    MDC.get(
                            CorrelationIdFilter
                                    .CORRELATION_ID_MDC_KEY
                    );

            if (correlationId != null
                    && !correlationId.isBlank()) {

                requestTemplate.header(
                        CorrelationIdFilter
                                .CORRELATION_ID_HEADER,
                        correlationId
                );
            }
        };
    }
}
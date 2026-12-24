package com.turf_management.payment_service.config;

import org.springframework.context.annotation.Bean;

import feign.Client;
import feign.RequestInterceptor;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InternalFeignConfig {

    private static final String INTERNAL_KEY_HEADER =
            "X-Internal-Service-Key";

    private final InternalServiceProperties properties;

    /**
     * Explicitly replaces Feign's default HttpURLConnection
     * client with OkHttp. OkHttp supports PATCH requests.
     */
//    @Bean
//    public Client feignClient() {
//
//        okhttp3.OkHttpClient okHttpClient =
//                new okhttp3.OkHttpClient.Builder()
//                        .build();
//
//        return new feign.okhttp.OkHttpClient(
//                okHttpClient
//        );
//    }

    @Bean
    public RequestInterceptor
            internalServiceKeyInterceptor() {

        return requestTemplate -> {

            String key =
                    properties.getKey();

            if (key == null || key.isBlank()) {
                throw new IllegalStateException(
                        "Internal service key is not configured"
                );
            }

            requestTemplate.header(
                    INTERNAL_KEY_HEADER,
                    key
            );
        };
    }
}
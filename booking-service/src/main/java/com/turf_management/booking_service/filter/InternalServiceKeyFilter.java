package com.turf_management.booking_service.filter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.turf_management.booking_service.config.InternalServiceProperties;
import com.turf_management.booking_service.exception.ErrorResponse;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class InternalServiceKeyFilter
        extends OncePerRequestFilter {

    public static final String INTERNAL_SERVICE_KEY_HEADER =
            "X-Internal-Service-Key";

    private static final String INTERNAL_PATH_PREFIX =
            "/api/bookings/internal/";

    private final InternalServiceProperties internalServiceProperties;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request) {

        return !request.getRequestURI()
                .startsWith(INTERNAL_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String receivedKey =
                request.getHeader(
                        INTERNAL_SERVICE_KEY_HEADER
                );

        if (!isValidInternalKey(receivedKey)) {
            writeUnauthorizedResponse(
                    request,
                    response
            );
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isValidInternalKey(
            String receivedKey) {

        String expectedKey =
                internalServiceProperties.getKey();

        if (receivedKey == null
                || receivedKey.isBlank()
                || expectedKey == null
                || expectedKey.isBlank()) {

            return false;
        }

        byte[] receivedBytes =
                receivedKey.getBytes(
                        StandardCharsets.UTF_8
                );

        byte[] expectedBytes =
                expectedKey.getBytes(
                        StandardCharsets.UTF_8
                );

        return MessageDigest.isEqual(
                receivedBytes,
                expectedBytes
        );
    }

    private void writeUnauthorizedResponse(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        ErrorResponse errorResponse =
                ErrorResponse.builder()
                        .timestamp(LocalDateTime.now())
                        .status(
                                HttpStatus.UNAUTHORIZED.value()
                        )
                        .error(
                                HttpStatus.UNAUTHORIZED
                                        .getReasonPhrase()
                        )
                        .message(
                                "Internal service authentication failed"
                        )
                        .path(request.getRequestURI())
                        .build();

        response.setStatus(
                HttpStatus.UNAUTHORIZED.value()
        );

        response.setContentType(
                MediaType.APPLICATION_JSON_VALUE
        );

        objectMapper.writeValue(
                response.getOutputStream(),
                errorResponse
        );
    }
}

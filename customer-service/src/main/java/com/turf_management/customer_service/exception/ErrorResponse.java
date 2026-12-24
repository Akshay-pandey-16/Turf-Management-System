package com.turf_management.customer_service.exception;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
@Getter
@Builder
public class ErrorResponse {
	
	private final LocalDateTime timestamp;
	private final int status;
	private final String error;
	private final String message;
	private final String path;

}

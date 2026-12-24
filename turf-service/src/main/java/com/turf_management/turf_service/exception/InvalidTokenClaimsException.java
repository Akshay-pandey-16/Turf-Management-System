package com.turf_management.turf_service.exception;

public class InvalidTokenClaimsException extends RuntimeException{

	private static final long serialVersionUID = 1L;

	public InvalidTokenClaimsException(String msg) {
		super(msg);
	}

	
}

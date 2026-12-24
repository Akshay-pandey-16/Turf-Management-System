package com.turf_management.customer_service.exception;

public class InvalidTokenClaimsException extends RuntimeException{

    private static final long serialVersionUID = 1L;
	
	public InvalidTokenClaimsException(String msg) {
		super(msg);
	}

	
}

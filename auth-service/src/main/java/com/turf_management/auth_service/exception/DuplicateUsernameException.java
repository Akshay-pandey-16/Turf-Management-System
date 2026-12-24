package com.turf_management.auth_service.exception;

public class DuplicateUsernameException extends RuntimeException{

	public DuplicateUsernameException(String msg) {
		super(msg);
	}
	
}

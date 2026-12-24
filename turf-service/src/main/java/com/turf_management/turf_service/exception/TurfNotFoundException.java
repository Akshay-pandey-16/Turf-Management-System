package com.turf_management.turf_service.exception;

public class TurfNotFoundException
        extends RuntimeException {

    /**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	public TurfNotFoundException(String message) {
        super(message);
    }
}
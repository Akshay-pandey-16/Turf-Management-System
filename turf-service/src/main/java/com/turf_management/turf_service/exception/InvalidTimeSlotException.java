package com.turf_management.turf_service.exception;

public class InvalidTimeSlotException extends RuntimeException{

	private static final long serialVersionUID = 1L;

	public InvalidTimeSlotException(String msg) {
		super(msg);
	}
	
	
}

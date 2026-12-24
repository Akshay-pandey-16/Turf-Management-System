package com.turf_management.auth_service.service;


import com.turf_management.auth_service.dto.CommonRegisterRequest;
import com.turf_management.auth_service.dto.CommonRegisterResponse;
import com.turf_management.auth_service.dto.auth.AuthResponse;
import com.turf_management.auth_service.dto.auth.LoginRequest;
import com.turf_management.auth_service.dto.auth.RegisterRequest;
import com.turf_management.auth_service.dto.auth.RegisterResponse;
import com.turf_management.auth_service.exception.InvalidCredentialsException;

public interface AuthService {

    CommonRegisterResponse registerOwner(CommonRegisterRequest request);
    
	CommonRegisterResponse registerCustomer(CommonRegisterRequest request);
	
	AuthResponse login(LoginRequest request) throws InvalidCredentialsException;
}

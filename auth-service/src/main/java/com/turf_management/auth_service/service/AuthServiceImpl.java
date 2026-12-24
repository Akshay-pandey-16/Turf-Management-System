package com.turf_management.auth_service.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.turf_management.auth_service.client.CustomerClient;
import com.turf_management.auth_service.dto.CommonRegisterRequest;
import com.turf_management.auth_service.dto.CommonRegisterResponse;
import com.turf_management.auth_service.dto.auth.AuthResponse;
import com.turf_management.auth_service.dto.auth.LoginRequest;
import com.turf_management.auth_service.dto.customer.CustomerRegistrationRequest;
import com.turf_management.auth_service.dto.customer.CustomerResponse;
import com.turf_management.auth_service.entity.Account;
import com.turf_management.auth_service.entity.Role;
import com.turf_management.auth_service.exception.DuplicateUsernameException;
import com.turf_management.auth_service.exception.InvalidCredentialsException;
import com.turf_management.auth_service.repository.AccountRepository;
import com.turf_management.auth_service.security.JwtService;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
	private final CustomerClient customerClient;
	private final AccountRepository accountRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;
//	private final JwtProperties jwtProperties;

	@Override
	@Transactional
	public CommonRegisterResponse registerOwner(CommonRegisterRequest request) {
		return registerAccount(request, Role.OWNER);
	}

	@Override
	@Transactional
	public CommonRegisterResponse registerCustomer(CommonRegisterRequest request) {
		return registerAccount(request, Role.CUSTOMER);
	}

	private CommonRegisterResponse registerAccount(CommonRegisterRequest request, Role assignedRole) {

		String email = request.getEmail().trim();

		if (accountRepository.existsByEmail(email)) {
			throw new DuplicateUsernameException("An account with this EmailId already exists");
		}

		Account account = Account.builder().email(email).passwordHash(passwordEncoder.encode(request.getPassword()))
				.role(assignedRole).enabled(false).build();

		Account savedAccount = accountRepository.save(account);
//		System.out.println(account.getId());
		CustomerRegistrationRequest cReq = CustomerRegistrationRequest.builder().accountId(savedAccount.getId())
				.email(request.getEmail()).fullName(request.getFullName()).contactNumber(request.getContactNumber()).role(savedAccount.getRole())
				.build();
		CustomerResponse cResp = customerClient.createCustomerProfile(cReq);
		savedAccount.setEnabled(true);

		return CommonRegisterResponse.builder().customerId(cResp.getCustomerId()).accountId(savedAccount.getId())
				.fullName(cResp.getFullName()).email(savedAccount.getEmail()).contactNumber(cResp.getContactNumber())
				.role(savedAccount.getRole().name())
				.message(assignedRole == Role.OWNER ? "Turf owner registered successfully"
						: "Customer registered successfully")
				.build();
	}

	@Override
	public AuthResponse login(LoginRequest request) throws InvalidCredentialsException {
		String normalizedEmail = request.getEmail().trim();

		try {
			authenticationManager
					.authenticate(new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword()));

		} catch (BadCredentialsException e) {
			// TODO: handle exception
			throw new InvalidCredentialsException("Invalid emailId or password");
		} catch (DisabledException e) {
			throw new InvalidCredentialsException("Account is disabled");
		}

//		JWT Token Generation

		Account account = accountRepository.findByEmail(normalizedEmail)
				.orElseThrow(() -> new InvalidCredentialsException("Invalid emailId or password"));
		String token = jwtService.generateToken(account);

		return AuthResponse.builder().token(token).email(account.getEmail()).role(account.getRole().name()).build();
	}

}

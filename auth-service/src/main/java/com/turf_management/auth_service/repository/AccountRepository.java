package com.turf_management.auth_service.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.turf_management.auth_service.entity.Account;


@Repository
public interface AccountRepository extends JpaRepository<Account, Long>{

	Optional<Account> findByEmail(String email);
	
	boolean existsByEmail(String email);
	
	
}

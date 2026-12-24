package com.turf_management.customer_service.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.turf_management.customer_service.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long>{
	boolean existsByEmail(String email);
	boolean existsByAccountId(Long Id);
	
//	boolean updateFullName(String fullName);
//	boolean updateContactNumber(String contactNum);
//	
	Optional<Customer> findByEmail(String email);
	Optional<Customer> findByAccountId(Long accountid);
}

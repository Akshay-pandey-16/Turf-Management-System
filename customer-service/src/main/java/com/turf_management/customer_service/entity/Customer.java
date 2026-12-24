package com.turf_management.customer_service.entity;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Builder
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name="customers")
public class Customer {
	
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name="customer_id")
	private Long customerId;
	
	@Column(nullable=false,name="account_id", unique= true)
	private Long accountId;
	
	@Column(nullable= false, length=50)
	private String fullName;
	
	@Enumerated(EnumType.STRING)
    @Column(
            name = "role",
            nullable = false,
            length = 20
    )
	private Role role;
	
	@Column(nullable=false, unique= true, length = 100)
	private String email;
	
	@Column(name="contact_number", nullable= false, length=15)
	private String contactNumber;
	
//	Getters and setters

	
	
}

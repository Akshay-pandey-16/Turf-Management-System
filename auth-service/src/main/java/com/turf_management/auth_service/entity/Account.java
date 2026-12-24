package com.turf_management.auth_service.entity;

import java.util.Collection;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name= "accounts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account implements UserDetails{

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@Column(name="user_email", nullable = false, unique = true)
	private String email;
	
	@Column(name="password_hash",nullable = false)
	private String passwordHash;
	
	@Enumerated(EnumType.STRING)
	@Column(name="role",nullable = false)
	private Role role;
	
	@Column(name="enabled" , nullable= false)
	private boolean enabled;

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		// TODO Auto-generated method stub
		return List.of(new SimpleGrantedAuthority("ROLE_"+role.name()));
//		return null;
	}

	@Override
	public String getPassword() {
		// TODO Auto-generated method stub
		return passwordHash;
//		return null;
	}

    public String getEmail() {
    	return getUsername();
    }
	
	@Override
	public String getUsername() {
		// TODO Auto-generated method stub
		return email;
//		return null;
	}
	
	
	@Override
	public boolean isEnabled() {
		return enabled;
	}
	
	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}
	
}

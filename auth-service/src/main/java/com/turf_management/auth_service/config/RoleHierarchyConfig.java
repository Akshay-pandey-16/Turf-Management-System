package com.turf_management.auth_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;

@Configuration
public class RoleHierarchyConfig {

		@Bean
		public RoleHierarchy roleHeirarchy() {
			return RoleHierarchyImpl.fromHierarchy(
					"""
					ROLE_ADMIN > ROLE_OWNER
					ROLE_OWNER > ROLE_CUSTOMER
					
					"""
					);
					
		}
}

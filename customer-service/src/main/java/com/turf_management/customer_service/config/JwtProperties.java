package com.turf_management.customer_service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix= "jwt")
public class JwtProperties {
	private String secret;
	private long expiration;
	private String issuer;
}

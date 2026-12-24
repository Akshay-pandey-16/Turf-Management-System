package com.turf_management.auth_service.security;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.turf_management.auth_service.config.JwtProperties;
import com.turf_management.auth_service.entity.Account;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class JwtService {
	private final JwtProperties jwtProperties;
	private final JwtEncoder jwtEncoder;
	
	
    public String generateToken(Account account) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusMillis(
            jwtProperties.getExpiration()
        );

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.getIssuer())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(account.getUsername())
                .claim("accountId", account.getId())
                .claim("role", account.getRole().name())
                .claim(
                    "authorities",
                    "ROLE_" + account.getRole().name()
                )
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .type("JWT")
                .build();

        JwtEncoderParameters parameters =
                JwtEncoderParameters.from(header, claims);

        return jwtEncoder.encode(parameters).getTokenValue();
    }
	
	
	
	
}

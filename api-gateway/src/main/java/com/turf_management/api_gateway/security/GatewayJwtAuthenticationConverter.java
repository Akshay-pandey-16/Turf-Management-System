package com.turf_management.api_gateway.security;

import java.util.List;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import reactor.core.publisher.Mono;

@Component
public class GatewayJwtAuthenticationConverter
        implements Converter<Jwt, Mono<AbstractAuthenticationToken>> {

    @Override
    public Mono<AbstractAuthenticationToken> convert(
            Jwt jwt) {

        String role = jwt.getClaimAsString("role");

        List<SimpleGrantedAuthority> authorities =
                role == null || role.isBlank()
                        ? List.of()
                        : List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + role
                                )
                        );

        return Mono.just(
                new JwtAuthenticationToken(
                        jwt,
                        authorities,
                        jwt.getSubject()
                )
        );
    }
}

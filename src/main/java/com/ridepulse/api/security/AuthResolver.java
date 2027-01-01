package com.ridepulse.api.security;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class AuthResolver {

    private final JwtService jwtService;

    public AuthResolver(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    public UUID requireRiderId(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new UnauthorizedException("Missing Bearer token");
        }
        String token = authorizationHeader.substring("Bearer ".length()).trim();
        if (token.isEmpty()) {
            throw new UnauthorizedException("Empty Bearer token");
        }
        return jwtService.verifyAndExtractRiderId(token);
    }
}

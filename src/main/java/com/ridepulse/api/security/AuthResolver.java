package com.ridepulse.api.security;

import org.springframework.stereotype.Component;

@Component
public class AuthResolver {

    private final JwtService jwtService;

    public AuthResolver(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    public Long requireRiderId(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new UnauthorizedException("Missing Bearer token");
        }
        String token = authorizationHeader.substring("Bearer ".length()).trim();
        if (token.isEmpty()) {
            throw new UnauthorizedException("Empty Bearer token");
        }
        return jwtService.verifyAndExtractRiderId(token);
    }

    public Long optionalRiderId(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authorizationHeader.substring("Bearer ".length()).trim();
        if (token.isEmpty()) {
            return null;
        }
        try {
            return jwtService.verifyAndExtractRiderId(token);
        } catch (UnauthorizedException ex) {
            return null;
        }
    }
}

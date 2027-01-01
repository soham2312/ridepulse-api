package com.ridepulse.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "test-secret-key-that-is-at-least-32-characters-long",
            3600,
            new ObjectMapper()
    );

    @Test
    void roundTripValidTokenReturnsRiderId() {
        UUID riderId = UUID.randomUUID();
        String token = jwtService.createToken(riderId, "soham_rides");
        assertEquals(riderId, jwtService.verifyAndExtractRiderId(token));
    }

    @Test
    void tamperedTokenIsRejected() {
        UUID riderId = UUID.randomUUID();
        String token = jwtService.createToken(riderId, "soham_rides");
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThrows(UnauthorizedException.class, () -> jwtService.verifyAndExtractRiderId(tampered));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService expiredService = new JwtService(
                "test-secret-key-that-is-at-least-32-characters-long",
                -10,
                new ObjectMapper()
        );
        String token = expiredService.createToken(UUID.randomUUID(), "soham_rides");
        assertThrows(UnauthorizedException.class, () -> expiredService.verifyAndExtractRiderId(token));
    }
}

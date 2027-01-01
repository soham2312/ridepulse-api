package com.ridepulse.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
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
    void roundTripValidAccessTokenReturnsRiderId() {
        UUID riderId = UUID.randomUUID();
        String token = jwtService.createToken(riderId, "soham_rides");
        assertEquals(riderId, jwtService.verifyAndExtractRiderId(token));
    }

    @Test
    void roundTripOnboardingTokenPreservesGoogleIdentityAndCannotActAsAccessToken() {
        GoogleUserInfo user = new GoogleUserInfo("google-sub-123", "Soham", "https://lh3.googleusercontent.com/a");
        String onboardingToken = jwtService.createOnboardingToken(user);

        GoogleUserInfo verified = jwtService.verifyOnboardingToken(onboardingToken);
        assertEquals("google-sub-123", verified.sub());
        assertEquals("Soham", verified.name());
        assertEquals("https://lh3.googleusercontent.com/a", verified.picture());

        assertThrows(UnauthorizedException.class, () -> jwtService.verifyAndExtractRiderId(onboardingToken));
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

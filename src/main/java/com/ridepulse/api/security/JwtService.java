package com.ridepulse.api.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class JwtService {

    private static final String HMAC_ALG = "HmacSHA256";
    private static final long ONBOARDING_TTL_SECONDS = 900L; // 15 minutes

    private final byte[] secret;
    private final long ttlSeconds;
    private final ObjectMapper objectMapper;

    public JwtService(
            @Value("${app.auth.jwt-secret}") String secret,
            @Value("${app.auth.jwt-ttl-seconds:604800}") long ttlSeconds,
            ObjectMapper objectMapper
    ) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = ttlSeconds;
        this.objectMapper = objectMapper;
    }

    public String createToken(Long riderId, String username) {
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", String.valueOf(riderId));
        claims.put("username", username);
        claims.put("purpose", "access");
        return signClaims(claims, ttlSeconds);
    }

    public String createOnboardingToken(GoogleUserInfo user) {
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("googleSub", user.sub());
        claims.put("name", user.name() == null ? "" : user.name());
        claims.put("picture", user.picture() == null ? "" : user.picture());
        claims.put("purpose", "onboarding");
        return signClaims(claims, ONBOARDING_TTL_SECONDS);
    }

    public Long verifyAndExtractRiderId(String token) {
        JsonNode payload = verifyAndReadPayload(token);
        String purpose = payload.path("purpose").asText("access");
        if (!"access".equals(purpose)) {
            throw new UnauthorizedException("Token is not an access token");
        }
        try {
            long id = Long.parseLong(payload.path("sub").asText());
            if (id <= 0) {
                throw new UnauthorizedException("Invalid rider ID in token");
            }
            return id;
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnauthorizedException("Invalid token subject");
        }
    }

    public GoogleUserInfo verifyOnboardingToken(String token) {
        JsonNode payload = verifyAndReadPayload(token);
        String purpose = payload.path("purpose").asText("");
        if (!"onboarding".equals(purpose)) {
            throw new UnauthorizedException("Invalid onboarding token");
        }
        String googleSub = payload.path("googleSub").asText("");
        if (googleSub.isBlank()) {
            throw new UnauthorizedException("Onboarding token missing Google identity");
        }
        String name = emptyToNull(payload.path("name").asText(""));
        String picture = emptyToNull(payload.path("picture").asText(""));
        return new GoogleUserInfo(googleSub, name, picture);
    }

    private String signClaims(Map<String, Object> customClaims, long lifetimeSeconds) {
        try {
            long now = Instant.now().getEpochSecond();
            Map<String, Object> payloadMap = new LinkedHashMap<>(customClaims);
            payloadMap.put("iat", now);
            payloadMap.put("exp", now + lifetimeSeconds);

            String headerJson = objectMapper.writeValueAsString(Map.of("alg", "HS256", "typ", "JWT"));
            String payloadJson = objectMapper.writeValueAsString(payloadMap);
            String header = base64UrlEncode(headerJson.getBytes(StandardCharsets.UTF_8));
            String payload = base64UrlEncode(payloadJson.getBytes(StandardCharsets.UTF_8));
            String signingInput = header + "." + payload;
            String signature = base64UrlEncode(sign(signingInput));
            return signingInput + "." + signature;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to sign JWT", ex);
        }
    }

    private JsonNode verifyAndReadPayload(String token) {
        try {
            if (token == null || token.isBlank()) {
                throw new UnauthorizedException("Missing token");
            }
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                throw new UnauthorizedException("Invalid token format");
            }
            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSig = sign(signingInput);
            byte[] actualSig = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(expectedSig, actualSig)) {
                throw new UnauthorizedException("Invalid token signature");
            }
            JsonNode payload = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            long exp = payload.path("exp").asLong(0);
            if (exp < Instant.now().getEpochSecond()) {
                throw new UnauthorizedException("Token expired");
            }
            return payload;
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnauthorizedException("Invalid token");
        }
    }

    private byte[] sign(String input) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALG);
        mac.init(new SecretKeySpec(secret, HMAC_ALG));
        return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
    }

    private String base64UrlEncode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String emptyToNull(String val) {
        return (val == null || val.isBlank()) ? null : val;
    }
}

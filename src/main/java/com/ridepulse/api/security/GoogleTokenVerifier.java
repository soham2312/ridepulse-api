package com.ridepulse.api.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class GoogleTokenVerifier {

    private final String googleClientId;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GoogleTokenVerifier(
            @Value("${app.auth.google-client-id:}") String googleClientId,
            ObjectMapper objectMapper
    ) {
        this.googleClientId = sanitizeClientId(googleClientId);
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(6))
                .build();
    }

    public GoogleUserInfo verify(String idToken, String accessToken) {
        if (accessToken != null && !accessToken.isBlank()) {
            return verifyAccessToken(accessToken.trim());
        }
        if (idToken != null && !idToken.isBlank()) {
            return verifyIdToken(idToken.trim());
        }
        throw new IllegalArgumentException("Either Google accessToken or idToken is required");
    }

    public GoogleUserInfo verify(String idToken) {
        return verify(idToken, null);
    }

    private GoogleUserInfo verifyAccessToken(String accessToken) {
        try {
            String encoded = URLEncoder.encode(accessToken, StandardCharsets.UTF_8);
            HttpRequest tokenInfoReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://oauth2.googleapis.com/tokeninfo?access_token=" + encoded))
                    .timeout(Duration.ofSeconds(6))
                    .GET()
                    .build();

            HttpResponse<String> tokenInfoRes = httpClient.send(tokenInfoReq, HttpResponse.BodyHandlers.ofString());
            if (tokenInfoRes.statusCode() != 200) {
                throw new UnauthorizedException("Invalid or expired Google access token");
            }

            JsonNode tokenInfo = objectMapper.readTree(tokenInfoRes.body());
            String aud = tokenInfo.path("aud").asText("");
            String azp = tokenInfo.path("azp").asText("");
            if (!googleClientId.isEmpty() && !googleClientId.equals(aud) && !googleClientId.equals(azp)) {
                throw new UnauthorizedException("Google OAuth client ID mismatch (check GOOGLE_CLIENT_ID on backend)");
            }

            HttpRequest userInfoReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://www.googleapis.com/oauth2/v3/userinfo"))
                    .header("Authorization", "Bearer " + accessToken)
                    .timeout(Duration.ofSeconds(6))
                    .GET()
                    .build();

            HttpResponse<String> userInfoRes = httpClient.send(userInfoReq, HttpResponse.BodyHandlers.ofString());
            if (userInfoRes.statusCode() != 200) {
                throw new UnauthorizedException("Failed to fetch Google user profile");
            }

            JsonNode profile = objectMapper.readTree(userInfoRes.body());
            String sub = profile.path("sub").asText("");
            if (sub.isBlank()) {
                sub = tokenInfo.path("sub").asText("");
            }
            if (sub.isBlank()) {
                throw new UnauthorizedException("Google profile missing subject identifier");
            }

            String name = profile.path("name").asText(null);
            String picture = profile.path("picture").asText(null);
            return new GoogleUserInfo(sub, name, picture);
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnauthorizedException("Could not verify Google access token");
        }
    }

    private GoogleUserInfo verifyIdToken(String idToken) {
        try {
            String encoded = URLEncoder.encode(idToken, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://oauth2.googleapis.com/tokeninfo?id_token=" + encoded))
                    .timeout(Duration.ofSeconds(6))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new UnauthorizedException("Invalid Google ID token");
            }

            JsonNode body = objectMapper.readTree(response.body());
            String aud = body.path("aud").asText("");
            if (!googleClientId.isEmpty() && !googleClientId.equals(aud)) {
                throw new UnauthorizedException("Google ID token audience mismatch (check GOOGLE_CLIENT_ID on backend)");
            }

            String sub = body.path("sub").asText("");
            if (sub.isBlank()) {
                throw new UnauthorizedException("Google ID token missing subject");
            }

            String name = body.path("name").asText(null);
            String picture = body.path("picture").asText(null);
            return new GoogleUserInfo(sub, name, picture);
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnauthorizedException("Could not verify Google ID token");
        }
    }

    static String sanitizeClientId(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.trim();
        if (cleaned.startsWith("NEXT_PUBLIC_GOOGLE_CLIENT_ID=")) {
            cleaned = cleaned.substring("NEXT_PUBLIC_GOOGLE_CLIENT_ID=".length()).trim();
        } else if (cleaned.startsWith("GOOGLE_CLIENT_ID=")) {
            cleaned = cleaned.substring("GOOGLE_CLIENT_ID=".length()).trim();
        }
        return cleaned.replaceAll("^[\"']+|[\"']+$", "").trim();
    }
}

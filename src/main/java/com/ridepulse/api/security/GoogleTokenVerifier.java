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
        this.googleClientId = googleClientId == null ? "" : googleClientId.trim();
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public GoogleUserInfo verify(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new IllegalArgumentException("idToken is required");
        }
        try {
            String encoded = URLEncoder.encode(idToken, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://oauth2.googleapis.com/tokeninfo?id_token=" + encoded))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new UnauthorizedException("Invalid Google ID token");
            }

            JsonNode body = objectMapper.readTree(response.body());
            String aud = body.path("aud").asText("");
            if (!googleClientId.isEmpty() && !googleClientId.equals(aud)) {
                throw new UnauthorizedException("Google ID token audience mismatch");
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
}

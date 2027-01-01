package com.ridepulse.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Value("${app.cors.allowed-origins:http://localhost:3000}")
    private String allowedOrigins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] sanitizedOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(CorsConfig::sanitizeOrigin)
                .filter(origin -> !origin.isEmpty())
                .toArray(String[]::new);

        registry.addMapping("/api/**")
                .allowedOrigins(sanitizedOrigins.length > 0 ? sanitizedOrigins : new String[]{"http://localhost:3000"})
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }

    static String sanitizeOrigin(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim().replaceAll("^[\"']+|[\"']+$", "").trim();
        return trimmed.replaceAll("/+$", "");
    }
}

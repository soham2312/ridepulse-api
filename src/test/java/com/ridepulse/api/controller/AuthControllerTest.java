package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.repository.RidePulseRepository;
import com.ridepulse.api.security.GoogleTokenVerifier;
import com.ridepulse.api.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    @MockitoBean
    private RidePulseRepository repository;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void googleLoginReturnsOnboardingRequiredForNewUserWithoutCreatingDbRow() throws Exception {
        GoogleUserInfo googleUser = new GoogleUserInfo("sub-new-1", "Soham Rider", "https://example.com/pic.png");
        when(googleTokenVerifier.verify(null, "ya29.access")).thenReturn(googleUser);
        when(repository.findRiderByGoogleSub("sub-new-1")).thenReturn(Optional.empty());
        when(jwtService.createOnboardingToken(any())).thenReturn("onboarding.jwt.token");

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accessToken\":\"ya29.access\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ONBOARDING_REQUIRED"))
                .andExpect(jsonPath("$.onboardingToken").value("onboarding.jwt.token"))
                .andExpect(jsonPath("$.prefill.displayName").value("Soham Rider"))
                .andExpect(jsonPath("$.prefill.suggestedUsername").value("soham_rider"));
    }

    @Test
    void googleLoginReturnsAuthenticatedSessionForExistingCompletedRider() throws Exception {
        Long riderId = 12L;
        GoogleUserInfo googleUser = new GoogleUserInfo("sub-existing", "Soham", "https://example.com/a.png");
        RiderSummaryDto summary = new RiderSummaryDto(
                riderId,
                "soham_rides",
                "Soham",
                "https://example.com/a.png",
                "Himalayan 450",
                true,
                "2027-01-01T00:00:00Z"
        );

        when(googleTokenVerifier.verify(null, "ya29.existing")).thenReturn(googleUser);
        when(repository.findRiderByGoogleSub("sub-existing")).thenReturn(Optional.of(summary));
        when(repository.findRiderPreferences(riderId)).thenReturn(List.of());
        when(jwtService.createToken(riderId, "soham_rides")).thenReturn("access.jwt.token");

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accessToken\":\"ya29.existing\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AUTHENTICATED"))
                .andExpect(jsonPath("$.token").value("access.jwt.token"))
                .andExpect(jsonPath("$.rider.id").value(12))
                .andExpect(jsonPath("$.rider.username").value("soham_rides"));
    }

    @Test
    void completeSignupCreatesAccountWithAutoIncrementIdAndIssuesAccessToken() throws Exception {
        Long riderId = 15L;
        Long optId = 102L;
        GoogleUserInfo googleUser = new GoogleUserInfo("sub-new-1", "Soham", "https://example.com/pic.png");
        RiderProfileResponse created = new RiderProfileResponse(
                riderId,
                "soham_adv",
                "Soham",
                "data:image/svg+xml;utf8,<svg/>",
                "Himalayan 450",
                true,
                "2027-01-02T00:00:00Z",
                List.of(new RiderPreferenceDto("terrain", "Terrain", optId, "ghats", "Ghats & Hairpins"))
        );

        when(jwtService.verifyOnboardingToken("onboarding.jwt")).thenReturn(googleUser);
        when(repository.createOrCompleteRiderAccount(
                eq("sub-new-1"),
                eq("soham_adv"),
                eq("Soham"),
                eq("data:image/svg+xml;utf8,<svg/>"),
                eq("Himalayan 450"),
                eq(List.of(optId))
        )).thenReturn(created);
        when(jwtService.createToken(riderId, "soham_adv")).thenReturn("new.access.jwt");

        String body = """
                {
                  "onboardingToken": "onboarding.jwt",
                  "username": "soham_adv",
                  "displayName": "Soham",
                  "avatarUrl": "data:image/svg+xml;utf8,<svg/>",
                  "bikeModel": "Himalayan 450",
                  "optionIds": [%d]
                }
                """.formatted(optId);

        mockMvc.perform(post("/api/auth/complete-signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("new.access.jwt"))
                .andExpect(jsonPath("$.rider.id").value(15))
                .andExpect(jsonPath("$.rider.username").value("soham_adv"))
                .andExpect(jsonPath("$.rider.avatarUrl").value("data:image/svg+xml;utf8,<svg/>"));
    }
}

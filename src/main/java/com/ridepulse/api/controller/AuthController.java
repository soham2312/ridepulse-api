package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.AuthSessionResponse;
import com.ridepulse.api.dto.ApiDtos.CompleteSignupRequest;
import com.ridepulse.api.dto.ApiDtos.GoogleAuthRequest;
import com.ridepulse.api.dto.ApiDtos.GoogleAuthResponse;
import com.ridepulse.api.dto.ApiDtos.GooglePrefillDto;
import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.repository.RidePulseRepository;
import com.ridepulse.api.security.GoogleTokenVerifier;
import com.ridepulse.api.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public static final String STATUS_AUTHENTICATED = "AUTHENTICATED";
    public static final String STATUS_ONBOARDING_REQUIRED = "ONBOARDING_REQUIRED";

    private final GoogleTokenVerifier googleTokenVerifier;
    private final RidePulseRepository repository;
    private final JwtService jwtService;

    public AuthController(
            GoogleTokenVerifier googleTokenVerifier,
            RidePulseRepository repository,
            JwtService jwtService
    ) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.repository = repository;
        this.jwtService = jwtService;
    }

    @PostMapping("/google")
    public ResponseEntity<GoogleAuthResponse> loginWithGoogle(@RequestBody GoogleAuthRequest request) {
        GoogleUserInfo googleUser = googleTokenVerifier.verify(request.idToken(), request.accessToken());
        Optional<RiderSummaryDto> existing = repository.findRiderByGoogleSub(googleUser.sub());

        if (existing.isPresent() && existing.get().onboardingCompleted()) {
            RiderSummaryDto riderSummary = existing.get();
            RiderProfileResponse profile = RidePulseRepository.toProfileResponse(
                    riderSummary,
                    repository.findRiderPreferences(riderSummary.id())
            );
            String accessToken = jwtService.createToken(riderSummary.id(), riderSummary.username());
            return ResponseEntity.ok(new GoogleAuthResponse(
                    STATUS_AUTHENTICATED,
                    accessToken,
                    profile,
                    null,
                    null
            ));
        }

        String displayName = existing
                .map(RiderSummaryDto::displayName)
                .filter(val -> val != null && !val.isBlank())
                .orElse(googleUser.name());
        String avatarUrl = existing
                .map(RiderSummaryDto::avatarUrl)
                .filter(val -> val != null && !val.isBlank())
                .orElse(googleUser.picture());
        String suggestedUsername = existing
                .map(RiderSummaryDto::username)
                .filter(val -> !val.startsWith("rider_"))
                .orElseGet(() -> buildSuggestedUsername(googleUser.name()));

        String onboardingToken = jwtService.createOnboardingToken(
                new GoogleUserInfo(googleUser.sub(), displayName, avatarUrl)
        );
        GooglePrefillDto prefill = new GooglePrefillDto(displayName, avatarUrl, suggestedUsername);

        return ResponseEntity.ok(new GoogleAuthResponse(
                STATUS_ONBOARDING_REQUIRED,
                null,
                null,
                onboardingToken,
                prefill
        ));
    }

    @PostMapping("/complete-signup")
    public ResponseEntity<AuthSessionResponse> completeSignup(@RequestBody CompleteSignupRequest request) {
        GoogleUserInfo googleUser = jwtService.verifyOnboardingToken(request.onboardingToken());

        String username = RiderController.validateAndNormalizeUsername(request.username());
        String displayName = trimToNull(request.displayName() != null ? request.displayName() : googleUser.name());
        String avatarUrl = RiderController.validateAvatarUrl(
                request.avatarUrl() != null && !request.avatarUrl().isBlank()
                        ? request.avatarUrl()
                        : googleUser.picture()
        );
        String bikeModel = trimToNull(request.bikeModel());

        RiderProfileResponse created = repository.createOrCompleteRiderAccount(
                googleUser.sub(),
                username,
                displayName,
                avatarUrl,
                bikeModel,
                request.optionIds()
        );
        String accessToken = jwtService.createToken(created.id(), created.username());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthSessionResponse(accessToken, created));
    }

    private static String buildSuggestedUsername(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }
        String slug = name.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (slug.length() > 24) {
            slug = slug.substring(0, 24);
        }
        return slug.length() >= 3 ? slug : "";
    }

    private static String trimToNull(String val) {
        if (val == null) {
            return null;
        }
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

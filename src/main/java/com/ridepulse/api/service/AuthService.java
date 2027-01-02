package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.GoogleAuthRequest;
import com.ridepulse.api.dto.ApiDtos.GoogleAuthResponse;
import com.ridepulse.api.dto.ApiDtos.GooglePrefillDto;
import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.security.GoogleTokenVerifier;
import com.ridepulse.api.security.JwtService;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class AuthService {

    public static final String STATUS_AUTHENTICATED = "AUTHENTICATED";
    public static final String STATUS_ONBOARDING_REQUIRED = "ONBOARDING_REQUIRED";

    private final GoogleTokenVerifier googleTokenVerifier;
    private final JwtService jwtService;
    private final RiderRepository riderRepository;

    public AuthService(
            GoogleTokenVerifier googleTokenVerifier,
            JwtService jwtService,
            RiderRepository riderRepository
    ) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.jwtService = jwtService;
        this.riderRepository = riderRepository;
    }

    @Transactional(readOnly = true)
    public GoogleAuthResponse loginWithGoogle(GoogleAuthRequest request) {
        GoogleUserInfo googleUser = googleTokenVerifier.verify(request.idToken(), request.accessToken());
        Optional<RiderSummaryDto> existing = riderRepository.findByGoogleSub(googleUser.sub());

        if (existing.isPresent() && existing.get().onboardingCompleted()) {
            RiderSummaryDto summary = existing.get();
            List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(summary.id());
            RiderProfileResponse profile = RiderService.toProfileResponse(summary, prefs);
            String accessToken = jwtService.createToken(summary.id(), summary.username());
            return new GoogleAuthResponse(
                    STATUS_AUTHENTICATED,
                    accessToken,
                    profile,
                    null,
                    null
            );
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
                .orElseGet(() -> RiderValidator.buildSuggestedUsername(googleUser.name()));

        String onboardingToken = jwtService.createOnboardingToken(
                new GoogleUserInfo(googleUser.sub(), displayName, avatarUrl)
        );
        GooglePrefillDto prefill = new GooglePrefillDto(displayName, avatarUrl, suggestedUsername);
        return new GoogleAuthResponse(
                STATUS_ONBOARDING_REQUIRED,
                null,
                null,
                onboardingToken,
                prefill
        );
    }
}

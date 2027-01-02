package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.AuthSessionResponse;
import com.ridepulse.api.dto.ApiDtos.CompleteSignupRequest;
import com.ridepulse.api.dto.ApiDtos.GoogleAuthRequest;
import com.ridepulse.api.dto.ApiDtos.GoogleAuthResponse;
import com.ridepulse.api.dto.ApiDtos.GooglePrefillDto;
import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.EndpointPipelineSpec;
import com.ridepulse.api.pipeline.OperationType;
import com.ridepulse.api.pipeline.PipelineExecutor;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.security.GoogleTokenVerifier;
import com.ridepulse.api.security.JwtService;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class AuthService {

    public static final String STATUS_AUTHENTICATED = "AUTHENTICATED";
    public static final String STATUS_ONBOARDING_REQUIRED = "ONBOARDING_REQUIRED";

    private record GoogleLookupOutcome(
            GoogleUserInfo googleUser,
            Optional<RiderSummaryDto> existingRider,
            List<RiderPreferenceDto> preferences
    ) {}

    private record PreparedSignupInput(
            String googleSub,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            List<Long> uniqueOptionIds
    ) {}

    private final PipelineExecutor pipelineExecutor;
    private final GoogleTokenVerifier googleTokenVerifier;
    private final JwtService jwtService;
    private final RiderRepository riderRepository;
    private final PreferenceRepository preferenceRepository;

    public AuthService(
            PipelineExecutor pipelineExecutor,
            GoogleTokenVerifier googleTokenVerifier,
            JwtService jwtService,
            RiderRepository riderRepository,
            PreferenceRepository preferenceRepository
    ) {
        this.pipelineExecutor = pipelineExecutor;
        this.googleTokenVerifier = googleTokenVerifier;
        this.jwtService = jwtService;
        this.riderRepository = riderRepository;
        this.preferenceRepository = preferenceRepository;
    }

    public GoogleAuthResponse loginWithGoogle(GoogleAuthRequest request) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("auth.googleLogin", OperationType.READ_ONLY)
                        .publicAccess()
                        // Verify Google token outside DB transaction so external HTTPS never holds a DB connection
                        .prepare(ctx -> googleTokenVerifier.verify(request.idToken(), request.accessToken()))
                        .executeDb(ctx -> {
                            GoogleUserInfo googleUser = ctx.payload();
                            Optional<RiderSummaryDto> existing = riderRepository.findByGoogleSub(googleUser.sub());
                            if (existing.isPresent() && existing.get().onboardingCompleted()) {
                                List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(existing.get().id());
                                return new GoogleLookupOutcome(googleUser, existing, prefs);
                            }
                            return new GoogleLookupOutcome(googleUser, existing, List.of());
                        })
                        .mapResponse(outcome -> {
                            Optional<RiderSummaryDto> existing = outcome.existingRider();
                            GoogleUserInfo googleUser = outcome.googleUser();

                            if (existing.isPresent() && existing.get().onboardingCompleted()) {
                                RiderSummaryDto summary = existing.get();
                                RiderProfileResponse profile = RiderService.toProfileResponse(summary, outcome.preferences());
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
                        })
        );
    }

    public AuthSessionResponse completeSignup(CompleteSignupRequest request) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("auth.completeSignup", OperationType.WRITE_TRANSACTIONAL)
                        .publicAccess()
                        .prepare(ctx -> {
                            GoogleUserInfo googleUser = jwtService.verifyOnboardingToken(request.onboardingToken());
                            String username = RiderValidator.validateAndNormalizeUsername(request.username());
                            String displayName = RiderValidator.trimToNull(
                                    request.displayName() != null ? request.displayName() : googleUser.name()
                            );
                            String avatarUrl = RiderValidator.validateAvatarUrl(
                                    request.avatarUrl() != null && !request.avatarUrl().isBlank()
                                            ? request.avatarUrl()
                                            : googleUser.picture()
                            );
                            String bikeModel = RiderValidator.trimToNull(request.bikeModel());
                            List<Long> uniqueIds = request.optionIds() == null
                                    ? List.of()
                                    : request.optionIds().stream().distinct().toList();
                            if (uniqueIds.isEmpty()) {
                                throw new IllegalArgumentException("Please select at least one riding preference");
                            }
                            return new PreparedSignupInput(
                                    googleUser.sub(),
                                    username,
                                    displayName,
                                    avatarUrl,
                                    bikeModel,
                                    uniqueIds
                            );
                        })
                        .executeDb(ctx -> {
                            PreparedSignupInput input = ctx.payload();
                            int validCount = preferenceRepository.countActiveOptionsByIds(input.uniqueOptionIds());
                            if (validCount != input.uniqueOptionIds().size()) {
                                throw new IllegalArgumentException("One or more preference optionIds are invalid or inactive");
                            }

                            Optional<RiderSummaryDto> existing = riderRepository.findByGoogleSub(input.googleSub());
                            Long riderId;
                            if (existing.isPresent()) {
                                riderId = existing.get().id();
                                if (riderRepository.existsByUsernameIgnoreCaseAndIdNot(input.username(), riderId)) {
                                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
                                }
                                riderRepository.updateRiderAndCompleteOnboarding(
                                        riderId,
                                        input.username(),
                                        input.displayName(),
                                        input.avatarUrl(),
                                        input.bikeModel()
                                );
                            } else {
                                if (riderRepository.existsByUsernameIgnoreCase(input.username())) {
                                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
                                }
                                riderId = riderRepository.insertRider(
                                        input.googleSub(),
                                        input.username(),
                                        input.displayName(),
                                        input.avatarUrl(),
                                        input.bikeModel(),
                                        true
                                );
                                if (riderId == null) {
                                    throw new IllegalStateException("Failed to generate rider ID");
                                }
                            }

                            riderRepository.deleteRiderPreferences(riderId);
                            riderRepository.insertRiderPreferencesBatch(riderId, input.uniqueOptionIds());

                            RiderSummaryDto savedRider = riderRepository.findById(riderId)
                                    .orElseThrow(() -> new NoSuchElementException("Rider not found"));
                            List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(riderId);
                            return RiderService.toProfileResponse(savedRider, prefs);
                        })
                        // Mint JWT only after the DB transaction has committed
                        .mapResponse(created -> new AuthSessionResponse(
                                jwtService.createToken(created.id(), created.username()),
                                created
                        ))
        );
    }
}

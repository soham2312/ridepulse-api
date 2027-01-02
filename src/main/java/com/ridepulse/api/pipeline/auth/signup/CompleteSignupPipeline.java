package com.ridepulse.api.pipeline.auth.signup;

import com.ridepulse.api.dto.ApiDtos.AuthSessionResponse;
import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.IWritePipeline;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.ValidationStep;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.security.JwtService;
import com.ridepulse.api.service.RiderService;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Component
public class CompleteSignupPipeline
        implements IWritePipeline<CompleteSignupCommand, CompleteSignupContext, AuthSessionResponse> {

    private final JwtService jwtService;
    private final ValidationStep validationStep;
    private final RiderRepository riderRepository;
    private final PreferenceRepository preferenceRepository;

    public CompleteSignupPipeline(
            JwtService jwtService,
            ValidationStep validationStep,
            RiderRepository riderRepository,
            PreferenceRepository preferenceRepository
    ) {
        this.jwtService = jwtService;
        this.validationStep = validationStep;
        this.riderRepository = riderRepository;
        this.preferenceRepository = preferenceRepository;
    }

    @Override
    public OperationType operationType() {
        return OperationType.COMPLETE_SIGNUP;
    }

    @Override
    public CompleteSignupContext initContext(CompleteSignupCommand command) {
        return new CompleteSignupContext(command);
    }

    @Override
    public List<IPipelineStep<? super CompleteSignupContext>> steps() {
        return List.of(
                this::verifyOnboardingTokenAndBuildContext, // 1. Verify onboarding token & build context
                this::fetchData,                            // 2. Fetch existing rider, username conflict & option count
                validationStep,                             // 3. Run ordered IValidators via ValidatorFactory
                this::calculateProfileFields,               // 4. Normalize handle, displayName, avatar & bike
                this::persistRiderAccount,                  // 5a. Fine-grained write: public.riders
                this::persistRiderPreferences,              // 5b. Fine-grained write: public.rider_preferences
                this::assembleSessionResult                 // 6. Build profile & mint access JWT
        );
    }

    private void verifyOnboardingTokenAndBuildContext(CompleteSignupContext ctx) {
        GoogleUserInfo googleUser = jwtService.verifyOnboardingToken(
                ctx.request() != null ? ctx.request().onboardingToken() : null
        );
        ctx.setGoogleUser(googleUser);
        ctx.setRawUsername(ctx.request() != null ? ctx.request().username() : null);

        String reqAvatar = ctx.request() != null ? ctx.request().avatarUrl() : null;
        ctx.setRawAvatarInput(reqAvatar != null && !reqAvatar.isBlank() ? reqAvatar : googleUser.picture());

        List<Long> opts = (ctx.request() == null || ctx.request().optionIds() == null)
                ? List.of()
                : ctx.request().optionIds().stream().distinct().toList();
        ctx.setUniqueOptionIds(opts);
    }

    private void fetchData(CompleteSignupContext ctx) {
        Optional<RiderSummaryDto> existing = riderRepository.findByGoogleSub(ctx.googleUser().sub());
        ctx.setExistingRider(existing);

        if (RiderValidator.isValidUsername(ctx.rawUsername())) {
            String candidate = ctx.rawUsername().trim();
            boolean taken = existing.isPresent()
                    ? riderRepository.existsByUsernameIgnoreCaseAndIdNot(candidate, existing.get().id())
                    : riderRepository.existsByUsernameIgnoreCase(candidate);
            ctx.setUsernameTaken(taken);
        }

        if (!ctx.uniqueOptionIds().isEmpty()) {
            ctx.setActiveOptionCount(preferenceRepository.countActiveOptionsByIds(ctx.uniqueOptionIds()));
        }
    }

    private void calculateProfileFields(CompleteSignupContext ctx) {
        ctx.setNormalizedUsername(RiderValidator.validateAndNormalizeUsername(ctx.rawUsername()));
        ctx.setResolvedDisplayName(RiderValidator.trimToNull(
                ctx.request().displayName() != null ? ctx.request().displayName() : ctx.googleUser().name()
        ));
        ctx.setResolvedAvatarUrl(RiderValidator.validateAvatarUrl(ctx.rawAvatarInput()));
        ctx.setResolvedBikeModel(RiderValidator.trimToNull(ctx.request().bikeModel()));
    }

    private void persistRiderAccount(CompleteSignupContext ctx) {
        Long riderId;
        if (ctx.existingRider().isPresent()) {
            riderId = ctx.existingRider().get().id();
            riderRepository.updateRiderAndCompleteOnboarding(
                    riderId,
                    ctx.normalizedUsername(),
                    ctx.resolvedDisplayName(),
                    ctx.resolvedAvatarUrl(),
                    ctx.resolvedBikeModel()
            );
        } else {
            riderId = riderRepository.insertRider(
                    ctx.googleUser().sub(),
                    ctx.normalizedUsername(),
                    ctx.resolvedDisplayName(),
                    ctx.resolvedAvatarUrl(),
                    ctx.resolvedBikeModel(),
                    true
            );
            if (riderId == null) {
                throw new IllegalStateException("Failed to generate rider ID");
            }
        }
        ctx.setPersistedRiderId(riderId);
        ctx.setCallerRiderId(riderId);
    }

    private void persistRiderPreferences(CompleteSignupContext ctx) {
        riderRepository.deleteRiderPreferences(ctx.persistedRiderId());
        riderRepository.insertRiderPreferencesBatch(ctx.persistedRiderId(), ctx.uniqueOptionIds());
    }

    private void assembleSessionResult(CompleteSignupContext ctx) {
        Long riderId = ctx.persistedRiderId();
        RiderSummaryDto saved = riderRepository.findById(riderId)
                .orElseThrow(() -> new NoSuchElementException("Rider not found"));
        List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(riderId);
        RiderProfileResponse profile = RiderService.toProfileResponse(saved, prefs);
        String accessToken = jwtService.createToken(profile.id(), profile.username());
        ctx.setResult(new AuthSessionResponse(accessToken, profile));
    }
}

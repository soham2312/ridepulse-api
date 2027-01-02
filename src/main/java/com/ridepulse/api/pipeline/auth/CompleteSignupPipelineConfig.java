package com.ridepulse.api.pipeline.auth;

import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineStageOrder;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.service.RiderService;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Configuration
public class CompleteSignupPipelineConfig {

    @Bean
    public IPipelineStep<CompleteSignupContext> completeSignupBuildContextStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return PipelineStageOrder.BUILD_CONTEXT; }
            @Override
            public void execute(CompleteSignupContext ctx) {
                ctx.setRawUsername(ctx.request() != null ? ctx.request().username() : null);
                String reqAvatar = ctx.request() != null ? ctx.request().avatarUrl() : null;
                ctx.setRawAvatarInput(
                        reqAvatar != null && !reqAvatar.isBlank()
                                ? reqAvatar
                                : ctx.googleUser().picture()
                );
                List<Long> opts = (ctx.request() == null || ctx.request().optionIds() == null)
                        ? List.of()
                        : ctx.request().optionIds().stream().distinct().toList();
                ctx.setUniqueOptionIds(opts);
            }
        };
    }

    @Bean
    public IPipelineStep<CompleteSignupContext> completeSignupFetchDataStep(
            RiderRepository riderRepository,
            PreferenceRepository preferenceRepository
    ) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return PipelineStageOrder.FETCH_DATA; }
            @Override
            public void execute(CompleteSignupContext ctx) {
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
                    ctx.setActiveOptionCount(
                            preferenceRepository.countActiveOptionsByIds(ctx.uniqueOptionIds())
                    );
                }
            }
        };
    }

    @Bean
    public IValidator<CompleteSignupContext> completeSignupUsernameFormatValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return 10; }
            @Override
            public void validate(CompleteSignupContext ctx) {
                RiderValidator.validateAndNormalizeUsername(ctx.rawUsername());
            }
        };
    }

    @Bean
    public IValidator<CompleteSignupContext> completeSignupAvatarValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return 20; }
            @Override
            public void validate(CompleteSignupContext ctx) {
                RiderValidator.validateAvatarUrl(ctx.rawAvatarInput());
            }
        };
    }

    @Bean
    public IValidator<CompleteSignupContext> completeSignupPreferencesValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return 30; }
            @Override
            public void validate(CompleteSignupContext ctx) {
                if (ctx.uniqueOptionIds().isEmpty()) {
                    throw new IllegalArgumentException("Please select at least one riding preference");
                }
                if (ctx.activeOptionCount() != ctx.uniqueOptionIds().size()) {
                    throw new IllegalArgumentException("One or more preference optionIds are invalid or inactive");
                }
            }
        };
    }

    @Bean
    public IValidator<CompleteSignupContext> completeSignupUsernameUniqueValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return 40; }
            @Override
            public void validate(CompleteSignupContext ctx) {
                if (ctx.isUsernameTaken()) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
                }
            }
        };
    }

    @Bean
    public IPipelineStep<CompleteSignupContext> completeSignupProcessStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return PipelineStageOrder.PROCESS_AND_CALCULATE; }
            @Override
            public void execute(CompleteSignupContext ctx) {
                ctx.setNormalizedUsername(RiderValidator.validateAndNormalizeUsername(ctx.rawUsername()));
                ctx.setResolvedDisplayName(RiderValidator.trimToNull(
                        ctx.request().displayName() != null
                                ? ctx.request().displayName()
                                : ctx.googleUser().name()
                ));
                ctx.setResolvedAvatarUrl(RiderValidator.validateAvatarUrl(ctx.rawAvatarInput()));
                ctx.setResolvedBikeModel(RiderValidator.trimToNull(ctx.request().bikeModel()));
            }
        };
    }

    @Bean
    public IPipelineStep<CompleteSignupContext> completeSignupPersistStep(RiderRepository riderRepository) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return PipelineStageOrder.PERSIST_WRITES; }
            @Override
            public void execute(CompleteSignupContext ctx) {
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

                riderRepository.deleteRiderPreferences(riderId);
                riderRepository.insertRiderPreferencesBatch(riderId, ctx.uniqueOptionIds());

                RiderSummaryDto saved = riderRepository.findById(riderId)
                        .orElseThrow(() -> new NoSuchElementException("Rider not found"));
                List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(riderId);
                ctx.setResult(RiderService.toProfileResponse(saved, prefs));
            }
        };
    }
}

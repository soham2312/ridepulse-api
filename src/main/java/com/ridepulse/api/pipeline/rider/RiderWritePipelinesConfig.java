package com.ridepulse.api.pipeline.rider;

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

@Configuration
public class RiderWritePipelinesConfig {

    // =========================================================================
    // OperationType.UPDATE_RIDER_PROFILE
    // =========================================================================

    @Bean
    public IPipelineStep<UpdateRiderProfileContext> updateProfileBuildContextStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return PipelineStageOrder.BUILD_CONTEXT; }
            @Override
            public void execute(UpdateRiderProfileContext ctx) {
                ctx.setRawUsername(ctx.request() != null ? ctx.request().username() : null);
                boolean keepAvatar = ctx.request() == null || ctx.request().avatarUrl() == null;
                ctx.setKeepExistingAvatar(keepAvatar);
                ctx.setRawAvatarInput(keepAvatar ? null : ctx.request().avatarUrl());
            }
        };
    }

    @Bean
    public IPipelineStep<UpdateRiderProfileContext> updateProfileFetchDataStep(RiderRepository riderRepository) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return PipelineStageOrder.FETCH_DATA; }
            @Override
            public void execute(UpdateRiderProfileContext ctx) {
                ctx.setCurrentRider(riderRepository.findById(ctx.callerRiderId()));
                if (RiderValidator.isValidUsername(ctx.rawUsername())) {
                    ctx.setUsernameTakenByOther(
                            riderRepository.existsByUsernameIgnoreCaseAndIdNot(
                                    ctx.rawUsername().trim(),
                                    ctx.callerRiderId()
                            )
                    );
                }
            }
        };
    }

    @Bean
    public IValidator<UpdateRiderProfileContext> updateProfileUsernameFormatValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(UpdateRiderProfileContext ctx) {
                RiderValidator.validateAndNormalizeUsername(ctx.rawUsername());
            }
        };
    }

    @Bean
    public IValidator<UpdateRiderProfileContext> updateProfileAvatarValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return 20; }
            @Override
            public void validate(UpdateRiderProfileContext ctx) {
                if (!ctx.keepExistingAvatar()) {
                    RiderValidator.validateAvatarUrl(ctx.rawAvatarInput());
                }
            }
        };
    }

    @Bean
    public IValidator<UpdateRiderProfileContext> updateProfileExistenceAndConflictValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return 30; }
            @Override
            public void validate(UpdateRiderProfileContext ctx) {
                if (ctx.currentRider().isEmpty()) {
                    throw new NoSuchElementException("Rider not found");
                }
                if (ctx.isUsernameTakenByOther()) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
                }
            }
        };
    }

    @Bean
    public IPipelineStep<UpdateRiderProfileContext> updateProfileProcessStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return PipelineStageOrder.PROCESS_AND_CALCULATE; }
            @Override
            public void execute(UpdateRiderProfileContext ctx) {
                RiderSummaryDto current = ctx.currentRider().orElseThrow();
                ctx.setNormalizedUsername(RiderValidator.validateAndNormalizeUsername(ctx.rawUsername()));
                ctx.setResolvedDisplayName(RiderValidator.trimToNull(ctx.request().displayName()));
                ctx.setResolvedAvatarUrl(
                        ctx.keepExistingAvatar()
                                ? current.avatarUrl()
                                : RiderValidator.validateAvatarUrl(ctx.rawAvatarInput())
                );
                ctx.setResolvedBikeModel(RiderValidator.trimToNull(ctx.request().bikeModel()));
            }
        };
    }

    @Bean
    public IPipelineStep<UpdateRiderProfileContext> updateProfilePersistStep(RiderRepository riderRepository) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return PipelineStageOrder.PERSIST_WRITES; }
            @Override
            public void execute(UpdateRiderProfileContext ctx) {
                Long riderId = ctx.callerRiderId();
                int rows = riderRepository.updateRider(
                        riderId,
                        ctx.normalizedUsername(),
                        ctx.resolvedDisplayName(),
                        ctx.resolvedAvatarUrl(),
                        ctx.resolvedBikeModel()
                );
                if (rows == 0) {
                    throw new NoSuchElementException("Rider not found");
                }
                RiderSummaryDto updated = riderRepository.findById(riderId)
                        .orElseThrow(() -> new NoSuchElementException("Rider not found"));
                List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(riderId);
                ctx.setResult(RiderService.toProfileResponse(updated, prefs));
            }
        };
    }

    // =========================================================================
    // OperationType.UPDATE_RIDER_PREFERENCES
    // =========================================================================

    @Bean
    public IPipelineStep<UpdateRiderPreferencesContext> updatePrefsBuildContextStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PREFERENCES; }
            @Override public int order() { return PipelineStageOrder.BUILD_CONTEXT; }
            @Override
            public void execute(UpdateRiderPreferencesContext ctx) {
                List<Long> unique = ctx.requestedOptionIds() == null
                        ? List.of()
                        : ctx.requestedOptionIds().stream().distinct().toList();
                ctx.setUniqueOptionIds(unique);
            }
        };
    }

    @Bean
    public IPipelineStep<UpdateRiderPreferencesContext> updatePrefsFetchDataStep(
            PreferenceRepository preferenceRepository
    ) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PREFERENCES; }
            @Override public int order() { return PipelineStageOrder.FETCH_DATA; }
            @Override
            public void execute(UpdateRiderPreferencesContext ctx) {
                if (!ctx.uniqueOptionIds().isEmpty()) {
                    ctx.setActiveOptionCount(
                            preferenceRepository.countActiveOptionsByIds(ctx.uniqueOptionIds())
                    );
                }
            }
        };
    }

    @Bean
    public IValidator<UpdateRiderPreferencesContext> updatePrefsOptionsActiveValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PREFERENCES; }
            @Override public int order() { return 10; }
            @Override
            public void validate(UpdateRiderPreferencesContext ctx) {
                if (!ctx.uniqueOptionIds().isEmpty()
                        && ctx.activeOptionCount() != ctx.uniqueOptionIds().size()) {
                    throw new IllegalArgumentException(
                            "One or more preference optionIds are invalid or inactive"
                    );
                }
            }
        };
    }

    @Bean
    public IPipelineStep<UpdateRiderPreferencesContext> updatePrefsProcessStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PREFERENCES; }
            @Override public int order() { return PipelineStageOrder.PROCESS_AND_CALCULATE; }
            @Override
            public void execute(UpdateRiderPreferencesContext ctx) {
                // Context already holds deduplicated & validated option IDs
            }
        };
    }

    @Bean
    public IPipelineStep<UpdateRiderPreferencesContext> updatePrefsPersistStep(RiderRepository riderRepository) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.UPDATE_RIDER_PREFERENCES; }
            @Override public int order() { return PipelineStageOrder.PERSIST_WRITES; }
            @Override
            public void execute(UpdateRiderPreferencesContext ctx) {
                Long riderId = ctx.callerRiderId();
                riderRepository.deleteRiderPreferences(riderId);
                if (!ctx.uniqueOptionIds().isEmpty()) {
                    riderRepository.insertRiderPreferencesBatch(riderId, ctx.uniqueOptionIds());
                    riderRepository.markOnboardingCompleted(riderId);
                }
                ctx.setResult(riderRepository.findRiderPreferences(riderId));
            }
        };
    }
}

package com.ridepulse.api.pipeline.rider.prefs;

import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.pipeline.core.AuthenticateCallerStep;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.IWritePipeline;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.ValidationStep;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UpdateRiderPreferencesPipeline
        implements IWritePipeline<UpdateRiderPreferencesCommand, UpdateRiderPreferencesContext, List<RiderPreferenceDto>> {

    private final AuthenticateCallerStep authenticateCallerStep;
    private final ValidationStep validationStep;
    private final PreferenceRepository preferenceRepository;
    private final RiderRepository riderRepository;

    public UpdateRiderPreferencesPipeline(
            AuthenticateCallerStep authenticateCallerStep,
            ValidationStep validationStep,
            PreferenceRepository preferenceRepository,
            RiderRepository riderRepository
    ) {
        this.authenticateCallerStep = authenticateCallerStep;
        this.validationStep = validationStep;
        this.preferenceRepository = preferenceRepository;
        this.riderRepository = riderRepository;
    }

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDER_PREFERENCES;
    }

    @Override
    public UpdateRiderPreferencesContext initContext(UpdateRiderPreferencesCommand command) {
        return new UpdateRiderPreferencesContext(command);
    }

    @Override
    public List<IPipelineStep<UpdateRiderPreferencesContext>> steps() {
        return List.of(
                authenticateCallerStep::execute, // 1. Authenticate caller riderId
                this::buildContext,              // 2. Deduplicate requested option IDs
                this::fetchData,                 // 3. Verify active option IDs in DB
                validationStep::execute,         // 4. Run ordered IValidators via ValidatorFactory
                this::replacePreferences,        // 5a. Fine-grained write: public.rider_preferences
                this::markOnboardingCompleted,   // 5b. Fine-grained write: public.riders
                this::assembleResult             // 6. Read back updated preferences
        );
    }

    private void buildContext(UpdateRiderPreferencesContext ctx) {
        List<Long> optionIds = (ctx.request() == null || ctx.request().optionIds() == null)
                ? List.of()
                : ctx.request().optionIds().stream().distinct().toList();
        ctx.setUniqueOptionIds(optionIds);
    }

    private void fetchData(UpdateRiderPreferencesContext ctx) {
        if (!ctx.uniqueOptionIds().isEmpty()) {
            ctx.setActiveOptionCount(preferenceRepository.countActiveOptionsByIds(ctx.uniqueOptionIds()));
        }
    }

    private void replacePreferences(UpdateRiderPreferencesContext ctx) {
        riderRepository.deleteRiderPreferences(ctx.callerRiderId());
        riderRepository.insertRiderPreferencesBatch(ctx.callerRiderId(), ctx.uniqueOptionIds());
    }

    private void markOnboardingCompleted(UpdateRiderPreferencesContext ctx) {
        if (!ctx.uniqueOptionIds().isEmpty()) {
            riderRepository.markOnboardingCompleted(ctx.callerRiderId());
        }
    }

    private void assembleResult(UpdateRiderPreferencesContext ctx) {
        ctx.setResult(riderRepository.findRiderPreferences(ctx.callerRiderId()));
    }
}

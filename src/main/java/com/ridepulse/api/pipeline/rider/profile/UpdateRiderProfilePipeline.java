package com.ridepulse.api.pipeline.rider.profile;

import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.pipeline.core.AuthenticateCallerStep;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.IWritePipeline;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.ValidationStep;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.service.RiderService;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.NoSuchElementException;

@Component
public class UpdateRiderProfilePipeline
        implements IWritePipeline<UpdateRiderProfileCommand, UpdateRiderProfileContext, RiderProfileResponse> {

    private final AuthenticateCallerStep authenticateCallerStep;
    private final ValidationStep validationStep;
    private final RiderRepository riderRepository;

    public UpdateRiderProfilePipeline(
            AuthenticateCallerStep authenticateCallerStep,
            ValidationStep validationStep,
            RiderRepository riderRepository
    ) {
        this.authenticateCallerStep = authenticateCallerStep;
        this.validationStep = validationStep;
        this.riderRepository = riderRepository;
    }

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDER_PROFILE;
    }

    @Override
    public UpdateRiderProfileContext initContext(UpdateRiderProfileCommand command) {
        return new UpdateRiderProfileContext(command);
    }

    @Override
    public List<IPipelineStep<UpdateRiderProfileContext>> steps() {
        return List.of(
                authenticateCallerStep::execute, // 1. Authenticate caller riderId
                this::buildContext,              // 2. Extract requested profile updates
                this::fetchData,                 // 3. Fetch current rider & username conflict
                validationStep::execute,         // 4. Run ordered IValidators via ValidatorFactory
                this::calculateProfile,          // 5. Merge & normalize profile fields
                this::persistProfile,            // 6. Fine-grained write: public.riders
                this::assembleResult             // 7. Reload updated profile + preferences
        );
    }

    private void buildContext(UpdateRiderProfileContext ctx) {
        UpdateRiderRequest req = ctx.request();
        if (req != null && req.username() != null && !req.username().isBlank()) {
            ctx.setUsernameUpdateRequested(true);
            ctx.setRequestedUsername(req.username().trim());
        }
        if (req != null && req.avatarUrl() != null) {
            ctx.setAvatarUpdateRequested(true);
            ctx.setRawAvatarInput(req.avatarUrl());
        }
    }

    private void fetchData(UpdateRiderProfileContext ctx) {
        ctx.setCurrentRider(riderRepository.findById(ctx.callerRiderId()));
        if (ctx.isUsernameUpdateRequested() && RiderValidator.isValidUsername(ctx.requestedUsername())) {
            ctx.setUsernameTaken(
                    riderRepository.existsByUsernameIgnoreCaseAndIdNot(
                            ctx.requestedUsername(),
                            ctx.callerRiderId()
                    )
            );
        }
    }

    private void calculateProfile(UpdateRiderProfileContext ctx) {
        RiderSummaryDto existing = ctx.currentRider().orElseThrow();
        UpdateRiderRequest req = ctx.request();

        ctx.setResolvedUsername(
                ctx.isUsernameUpdateRequested()
                        ? RiderValidator.validateAndNormalizeUsername(ctx.requestedUsername())
                        : existing.username()
        );
        ctx.setResolvedDisplayName(
                req != null && req.displayName() != null
                        ? RiderValidator.trimToNull(req.displayName())
                        : existing.displayName()
        );
        ctx.setResolvedAvatarUrl(
                ctx.isAvatarUpdateRequested()
                        ? RiderValidator.validateAvatarUrl(ctx.rawAvatarInput())
                        : existing.avatarUrl()
        );
        ctx.setResolvedBikeModel(
                req != null && req.bikeModel() != null
                        ? RiderValidator.trimToNull(req.bikeModel())
                        : existing.bikeModel()
        );
    }

    private void persistProfile(UpdateRiderProfileContext ctx) {
        riderRepository.updateRider(
                ctx.callerRiderId(),
                ctx.resolvedUsername(),
                ctx.resolvedDisplayName(),
                ctx.resolvedAvatarUrl(),
                ctx.resolvedBikeModel()
        );
    }

    private void assembleResult(UpdateRiderProfileContext ctx) {
        RiderSummaryDto updated = riderRepository.findById(ctx.callerRiderId())
                .orElseThrow(() -> new NoSuchElementException("Rider not found"));
        List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(ctx.callerRiderId());
        ctx.setResult(RiderService.toProfileResponse(updated, prefs));
    }
}

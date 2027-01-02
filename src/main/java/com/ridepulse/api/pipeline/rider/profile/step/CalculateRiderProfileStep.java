package com.ridepulse.api.pipeline.rider.profile.step;

import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileContext;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class CalculateRiderProfileStep implements IPipelineStep<UpdateRiderProfileContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDER_PROFILE);
    }

    @Override
    public int order() {
        return PipelineOrder.PROCESS;
    }

    @Override
    public void execute(UpdateRiderProfileContext ctx) {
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
}

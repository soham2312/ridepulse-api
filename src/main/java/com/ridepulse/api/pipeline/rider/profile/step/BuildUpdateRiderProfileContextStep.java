package com.ridepulse.api.pipeline.rider.profile.step;

import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileContext;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class BuildUpdateRiderProfileContextStep implements IPipelineStep<UpdateRiderProfileContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDER_PROFILE);
    }

    @Override
    public int order() {
        return PipelineOrder.BUILD_CONTEXT;
    }

    @Override
    public void execute(UpdateRiderProfileContext ctx) {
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
}

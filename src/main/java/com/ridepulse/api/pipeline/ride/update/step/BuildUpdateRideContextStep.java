package com.ridepulse.api.pipeline.ride.update.step;

import com.ridepulse.api.dto.ApiDtos.UpdateRideRequest;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class BuildUpdateRideContextStep implements IPipelineStep<UpdateRideContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.BUILD_CONTEXT;
    }

    @Override
    public void execute(UpdateRideContext ctx) {
        UpdateRideRequest req = ctx.request();
        if (req != null) {
            ctx.setTrimmedHostNote(RiderValidator.trimToNull(req.hostNote()));
            if (req.optionIds() != null) {
                ctx.setUniqueOptionIds(req.optionIds().stream().distinct().toList());
            }
        }
    }
}

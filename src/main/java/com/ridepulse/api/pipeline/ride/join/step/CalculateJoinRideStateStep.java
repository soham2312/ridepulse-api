package com.ridepulse.api.pipeline.ride.join.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.join.JoinRideContext;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class CalculateJoinRideStateStep implements IPipelineStep<JoinRideContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.JOIN_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.PROCESS;
    }

    @Override
    public void execute(JoinRideContext ctx) {
        ctx.setAlreadyJoined(ctx.existingRide().orElseThrow().joinedByMe());
    }
}

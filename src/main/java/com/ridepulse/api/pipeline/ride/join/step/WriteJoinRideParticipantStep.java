package com.ridepulse.api.pipeline.ride.join.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.join.JoinRideContext;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteJoinRideParticipantStep implements IPipelineStep<JoinRideContext> {

    private final RideRepository rideRepository;

    public WriteJoinRideParticipantStep(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.JOIN_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(JoinRideContext ctx) {
        if (!ctx.isAlreadyJoined()) {
            rideRepository.upsertParticipantJoined(ctx.rideId(), ctx.callerRiderId(), "rider");
        }
    }
}

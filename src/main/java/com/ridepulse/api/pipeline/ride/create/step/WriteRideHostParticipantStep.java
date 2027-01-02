package com.ridepulse.api.pipeline.ride.create.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteRideHostParticipantStep implements IPipelineStep<CreateRideContext> {

    private final RideRepository rideRepository;

    public WriteRideHostParticipantStep(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.CREATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_SECONDARY;
    }

    @Override
    public void execute(CreateRideContext ctx) {
        String joinedAt = rideRepository.insertHostParticipantReturningJoinedAt(
                ctx.createdRideId(),
                ctx.callerRiderId()
        );
        ctx.setHostJoinedAt(joinedAt);
    }
}

package com.ridepulse.api.pipeline.ride.create.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteRideStopsStep implements IPipelineStep<CreateRideContext> {

    private final RideRepository rideRepository;

    public WriteRideStopsStep(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.CREATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_QUATERNARY;
    }

    @Override
    public void execute(CreateRideContext ctx) {
        ctx.setInsertedStops(rideRepository.insertRideStopsBatch(ctx.createdRideId(), ctx.preparedStops()));
    }
}

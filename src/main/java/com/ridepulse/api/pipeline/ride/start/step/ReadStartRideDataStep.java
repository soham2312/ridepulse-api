package com.ridepulse.api.pipeline.ride.start.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.start.StartRideContext;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReadStartRideDataStep implements IPipelineStep<StartRideContext> {

    private final RideRepository rideRepository;

    public ReadStartRideDataStep(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.START_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(StartRideContext ctx) {
        if (ctx.rideId() != null) {
            ctx.setExistingRide(rideRepository.findRideForUpdate(ctx.rideId()));
        }
    }
}

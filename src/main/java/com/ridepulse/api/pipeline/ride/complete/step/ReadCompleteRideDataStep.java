package com.ridepulse.api.pipeline.ride.complete.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.complete.CompleteRideContext;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReadCompleteRideDataStep implements IPipelineStep<CompleteRideContext> {

    private final RideRepository rideRepository;

    public ReadCompleteRideDataStep(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.COMPLETE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(CompleteRideContext ctx) {
        if (ctx.rideId() != null) {
            ctx.setExistingRide(rideRepository.findRideForUpdate(ctx.rideId()));
        }
    }
}

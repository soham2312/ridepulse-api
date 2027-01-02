package com.ridepulse.api.pipeline.ride.update.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteUpdateRideStopsStep implements IPipelineStep<UpdateRideContext> {

    private final RideRepository rideRepository;

    public WriteUpdateRideStopsStep(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_TERTIARY;
    }

    @Override
    public void execute(UpdateRideContext ctx) {
        if (ctx.preparedStops() != null) {
            rideRepository.deleteRideStops(ctx.rideId());
            rideRepository.insertRideStopsBatch(ctx.rideId(), ctx.preparedStops());
        }
    }
}

package com.ridepulse.api.pipeline.ride.update.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteUpdateRideStep implements IPipelineStep<UpdateRideContext> {

    private final RideRepository rideRepository;

    public WriteUpdateRideStep(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(UpdateRideContext ctx) {
        rideRepository.updateRide(
                ctx.rideId(),
                ctx.targetTitle(),
                ctx.targetDescription(),
                ctx.targetRouteSummary(),
                ctx.targetRideStyle(),
                ctx.targetDistanceKm(),
                ctx.targetStartTime(),
                ctx.targetStartLat(),
                ctx.targetStartLng(),
                ctx.targetEndLat(),
                ctx.targetEndLng(),
                ctx.targetMaxRiders(),
                ctx.targetStatus(),
                ctx.targetHostPhone()
        );
    }
}

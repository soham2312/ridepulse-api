package com.ridepulse.api.pipeline.ride.join.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.join.JoinRideContext;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReadJoinRideDataStep implements IPipelineStep<JoinRideContext> {

    private final RideRepository rideRepository;
    private final RiderRepository riderRepository;

    public ReadJoinRideDataStep(RideRepository rideRepository, RiderRepository riderRepository) {
        this.rideRepository = rideRepository;
        this.riderRepository = riderRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.JOIN_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(JoinRideContext ctx) {
        ctx.setExistingRide(rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId()));
        ctx.setCallerRider(riderRepository.findById(ctx.callerRiderId()));
    }
}

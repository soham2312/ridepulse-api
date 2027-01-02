package com.ridepulse.api.pipeline.ride.create.step;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteRideStep implements IPipelineStep<CreateRideContext> {

    private final RideRepository rideRepository;

    public WriteRideStep(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.CREATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(CreateRideContext ctx) {
        CreateRideRequest req = ctx.request();
        Long rideId = rideRepository.insertRide(
                ctx.callerRiderId(),
                ctx.trimmedTitle(),
                ctx.trimmedDescription(),
                ctx.trimmedRouteSummary(),
                ctx.normalizedRideStyle(),
                req.distanceKm(),
                ctx.parsedStartTime(),
                ctx.startLat(),
                ctx.startLng(),
                ctx.endLat(),
                ctx.endLng(),
                req.maxRiders(),
                ctx.trimmedHostPhone()
        );
        if (rideId == null) {
            throw new IllegalStateException("Failed to create ride");
        }
        ctx.setCreatedRideId(rideId);
    }
}

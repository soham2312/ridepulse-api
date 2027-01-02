package com.ridepulse.api.pipeline.ride.update.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
public class ReadUpdateRideDataStep implements IPipelineStep<UpdateRideContext> {

    private final RideRepository rideRepository;
    private final PreferenceRepository preferenceRepository;

    public ReadUpdateRideDataStep(
            RideRepository rideRepository,
            PreferenceRepository preferenceRepository
    ) {
        this.rideRepository = rideRepository;
        this.preferenceRepository = preferenceRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(UpdateRideContext ctx) {
        Optional<ExistingRideRow> existing = rideRepository.findRideForUpdate(ctx.rideId());
        ctx.setExistingRide(existing);
        if (existing.isPresent()) {
            ctx.setExistingStops(rideRepository.findRideStops(ctx.rideId()));
        }
        if (ctx.uniqueOptionIds() != null && !ctx.uniqueOptionIds().isEmpty()) {
            ctx.setActiveOptionCodes(
                    preferenceRepository.findActiveOptionCodesByIds(ctx.uniqueOptionIds())
            );
        }
    }
}

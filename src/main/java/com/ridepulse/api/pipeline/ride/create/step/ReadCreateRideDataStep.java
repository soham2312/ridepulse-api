package com.ridepulse.api.pipeline.ride.create.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReadCreateRideDataStep implements IPipelineStep<CreateRideContext> {

    private final RiderRepository riderRepository;
    private final PreferenceRepository preferenceRepository;

    public ReadCreateRideDataStep(
            RiderRepository riderRepository,
            PreferenceRepository preferenceRepository
    ) {
        this.riderRepository = riderRepository;
        this.preferenceRepository = preferenceRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.CREATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(CreateRideContext ctx) {
        ctx.setHostRider(riderRepository.findById(ctx.callerRiderId()));
        if (!ctx.uniqueOptionIds().isEmpty()) {
            ctx.setActiveOptionCodes(preferenceRepository.findActiveOptionCodesByIds(ctx.uniqueOptionIds()));
        }
    }
}

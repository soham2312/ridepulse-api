package com.ridepulse.api.pipeline.rider.profile.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileContext;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteRiderProfileStep implements IPipelineStep<UpdateRiderProfileContext> {

    private final RiderRepository riderRepository;

    public WriteRiderProfileStep(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDER_PROFILE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(UpdateRiderProfileContext ctx) {
        riderRepository.updateRider(
                ctx.callerRiderId(),
                ctx.resolvedUsername(),
                ctx.resolvedDisplayName(),
                ctx.resolvedAvatarUrl(),
                ctx.resolvedBikeModel()
        );
    }
}

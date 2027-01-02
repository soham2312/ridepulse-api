package com.ridepulse.api.pipeline.rider.profile.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileContext;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReadUpdateRiderProfileDataStep implements IPipelineStep<UpdateRiderProfileContext> {

    private final RiderRepository riderRepository;

    public ReadUpdateRiderProfileDataStep(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDER_PROFILE);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(UpdateRiderProfileContext ctx) {
        ctx.setCurrentRider(riderRepository.findById(ctx.callerRiderId()));
        if (ctx.isUsernameUpdateRequested() && RiderValidator.isValidUsername(ctx.requestedUsername())) {
            ctx.setUsernameTaken(
                    riderRepository.existsByUsernameIgnoreCaseAndIdNot(
                            ctx.requestedUsername(),
                            ctx.callerRiderId()
                    )
            );
        }
    }
}

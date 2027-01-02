package com.ridepulse.api.pipeline.auth.signup.step;

import com.ridepulse.api.pipeline.auth.signup.CompleteSignupContext;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteSignupRiderStep implements IPipelineStep<CompleteSignupContext> {

    private final RiderRepository riderRepository;

    public WriteSignupRiderStep(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.COMPLETE_SIGNUP);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(CompleteSignupContext ctx) {
        Long riderId;
        if (ctx.existingRider().isPresent()) {
            riderId = ctx.existingRider().get().id();
            riderRepository.updateRiderAndCompleteOnboarding(
                    riderId,
                    ctx.normalizedUsername(),
                    ctx.resolvedDisplayName(),
                    ctx.resolvedAvatarUrl(),
                    ctx.resolvedBikeModel()
            );
        } else {
            riderId = riderRepository.insertRider(
                    ctx.googleUser().sub(),
                    ctx.normalizedUsername(),
                    ctx.resolvedDisplayName(),
                    ctx.resolvedAvatarUrl(),
                    ctx.resolvedBikeModel(),
                    true
            );
            if (riderId == null) {
                throw new IllegalStateException("Failed to generate rider ID");
            }
        }
        ctx.setPersistedRiderId(riderId);
        ctx.setCallerRiderId(riderId);
    }
}

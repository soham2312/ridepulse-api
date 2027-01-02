package com.ridepulse.api.pipeline.auth.signup.step;

import com.ridepulse.api.pipeline.auth.signup.CompleteSignupContext;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class CalculateSignupProfileStep implements IPipelineStep<CompleteSignupContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.COMPLETE_SIGNUP);
    }

    @Override
    public int order() {
        return PipelineOrder.PROCESS;
    }

    @Override
    public void execute(CompleteSignupContext ctx) {
        ctx.setNormalizedUsername(RiderValidator.validateAndNormalizeUsername(ctx.rawUsername()));
        ctx.setResolvedDisplayName(RiderValidator.trimToNull(
                ctx.request().displayName() != null ? ctx.request().displayName() : ctx.googleUser().name()
        ));
        ctx.setResolvedAvatarUrl(RiderValidator.validateAvatarUrl(ctx.rawAvatarInput()));
        ctx.setResolvedBikeModel(RiderValidator.trimToNull(ctx.request().bikeModel()));
    }
}

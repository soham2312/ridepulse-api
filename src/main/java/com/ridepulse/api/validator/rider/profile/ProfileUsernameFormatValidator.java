package com.ridepulse.api.validator.rider.profile;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileContext;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

@Component
public class ProfileUsernameFormatValidator implements IValidator<UpdateRiderProfileContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDER_PROFILE;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(UpdateRiderProfileContext ctx) {
        if (ctx.isUsernameUpdateRequested()) {
            RiderValidator.validateAndNormalizeUsername(ctx.requestedUsername());
        }
    }
}

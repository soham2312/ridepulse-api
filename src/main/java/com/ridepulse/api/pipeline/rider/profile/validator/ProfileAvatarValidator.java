package com.ridepulse.api.pipeline.rider.profile.validator;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileContext;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

/**
 * Step 3 (order 30) validator for {@link OperationType#UPDATE_RIDER_PROFILE}:
 * validates the avatar URL or data URI when an avatar update is requested.
 */
@Component
public class ProfileAvatarValidator implements IValidator<UpdateRiderProfileContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDER_PROFILE;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void validate(UpdateRiderProfileContext ctx) {
        if (ctx.isAvatarUpdateRequested()) {
            RiderValidator.validateAvatarUrl(ctx.rawAvatarInput());
        }
    }
}

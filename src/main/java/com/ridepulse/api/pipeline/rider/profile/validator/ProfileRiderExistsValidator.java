package com.ridepulse.api.pipeline.rider.profile.validator;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

/**
 * Step 1 (order 10) validator for {@link OperationType#UPDATE_RIDER_PROFILE}:
 * verifies the authenticated rider exists before any field validation runs.
 */
@Component
public class ProfileRiderExistsValidator implements IValidator<UpdateRiderProfileContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDER_PROFILE;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(UpdateRiderProfileContext ctx) {
        if (ctx.currentRider().isEmpty()) {
            throw new NoSuchElementException("Rider not found");
        }
    }
}

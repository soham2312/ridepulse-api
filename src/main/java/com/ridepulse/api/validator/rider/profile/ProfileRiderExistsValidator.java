package com.ridepulse.api.validator.rider.profile;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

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

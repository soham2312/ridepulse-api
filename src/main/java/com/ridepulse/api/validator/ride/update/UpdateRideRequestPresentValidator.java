package com.ridepulse.api.validator.ride.update;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import org.springframework.stereotype.Component;

@Component
public class UpdateRideRequestPresentValidator implements IValidator<UpdateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDE;
    }

    @Override
    public int order() {
        return 5;
    }

    @Override
    public void validate(UpdateRideContext ctx) {
        if (ctx.request() == null) {
            throw new IllegalArgumentException("Update request body is required");
        }
    }
}

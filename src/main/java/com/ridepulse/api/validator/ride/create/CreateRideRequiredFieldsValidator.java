package com.ridepulse.api.validator.ride.create;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import org.springframework.stereotype.Component;

@Component
public class CreateRideRequiredFieldsValidator implements IValidator<CreateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.CREATE_RIDE;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(CreateRideContext ctx) {
        if (ctx.trimmedTitle().isEmpty()) {
            throw new IllegalArgumentException("Ride title is required");
        }
        if (ctx.trimmedRouteSummary().isEmpty()) {
            throw new IllegalArgumentException("Route summary is required (e.g. Bangalore -> Coorg)");
        }
        if (ctx.rawStartTime().isEmpty()) {
            throw new IllegalArgumentException("Start date/time is required");
        }
    }
}

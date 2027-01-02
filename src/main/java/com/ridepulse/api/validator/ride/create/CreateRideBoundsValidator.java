package com.ridepulse.api.validator.ride.create;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import org.springframework.stereotype.Component;

@Component
public class CreateRideBoundsValidator implements IValidator<CreateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.CREATE_RIDE;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void validate(CreateRideContext ctx) {
        CreateRideRequest req = ctx.request();
        if (req.maxRiders() != null && req.maxRiders() < 2) {
            throw new IllegalArgumentException("maxRiders must be at least 2");
        }
        if (req.distanceKm() != null && req.distanceKm() < 1) {
            throw new IllegalArgumentException("distanceKm must be greater than 0");
        }
    }
}

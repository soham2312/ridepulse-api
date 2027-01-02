package com.ridepulse.api.validator.ride.update;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class UpdateRideExistsValidator implements IValidator<UpdateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDE;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(UpdateRideContext ctx) {
        if (ctx.existingRide().isEmpty()) {
            throw new NoSuchElementException("Ride not found");
        }
    }
}

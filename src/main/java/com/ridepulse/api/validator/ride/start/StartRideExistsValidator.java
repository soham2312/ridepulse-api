package com.ridepulse.api.validator.ride.start;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.start.StartRideContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class StartRideExistsValidator implements IValidator<StartRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.START_RIDE;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(StartRideContext ctx) {
        if (ctx.existingRide().isEmpty()) {
            throw new NoSuchElementException("Ride not found");
        }
    }
}

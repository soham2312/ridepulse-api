package com.ridepulse.api.validator.ride.join;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.join.JoinRideContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class JoinRideExistsValidator implements IValidator<JoinRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.JOIN_RIDE;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(JoinRideContext ctx) {
        if (ctx.existingRide().isEmpty()) {
            throw new NoSuchElementException("Ride not found");
        }
    }
}

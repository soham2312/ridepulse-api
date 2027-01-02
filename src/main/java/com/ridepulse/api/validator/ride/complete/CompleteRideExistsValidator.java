package com.ridepulse.api.validator.ride.complete;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.complete.CompleteRideContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class CompleteRideExistsValidator implements IValidator<CompleteRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.COMPLETE_RIDE;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(CompleteRideContext ctx) {
        if (ctx.existingRide().isEmpty()) {
            throw new NoSuchElementException("Ride not found");
        }
    }
}

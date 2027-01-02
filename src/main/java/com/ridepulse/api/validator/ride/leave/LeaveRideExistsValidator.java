package com.ridepulse.api.validator.ride.leave;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.leave.LeaveRideContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class LeaveRideExistsValidator implements IValidator<LeaveRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.LEAVE_RIDE;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(LeaveRideContext ctx) {
        if (ctx.existingRide().isEmpty()) {
            throw new NoSuchElementException("Ride not found");
        }
    }
}

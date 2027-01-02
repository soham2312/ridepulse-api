package com.ridepulse.api.validator.ride.leave;

import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.leave.LeaveRideContext;
import org.springframework.stereotype.Component;

@Component
public class LeaveRideHostCannotLeaveValidator implements IValidator<LeaveRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.LEAVE_RIDE;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(LeaveRideContext ctx) {
        RideSummaryDto ride = ctx.existingRide().orElseThrow();
        if (ride.creatorId().equals(ctx.callerRiderId())) {
            throw new IllegalArgumentException("The ride host cannot leave their own trip");
        }
    }
}

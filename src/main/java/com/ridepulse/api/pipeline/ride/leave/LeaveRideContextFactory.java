package com.ridepulse.api.pipeline.ride.leave;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class LeaveRideContextFactory implements IContextFactory<LeaveRideCommand, LeaveRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.LEAVE_RIDE;
    }

    @Override
    public LeaveRideContext create(LeaveRideCommand command) {
        return new LeaveRideContext(command);
    }
}

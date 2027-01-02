package com.ridepulse.api.pipeline.ride.update;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class UpdateRideContextFactory implements IContextFactory<UpdateRideCommand, UpdateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDE;
    }

    @Override
    public UpdateRideContext create(UpdateRideCommand command) {
        return new UpdateRideContext(command);
    }
}

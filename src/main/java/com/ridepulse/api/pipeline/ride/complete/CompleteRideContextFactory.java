package com.ridepulse.api.pipeline.ride.complete;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class CompleteRideContextFactory
        implements IContextFactory<CompleteRideCommand, CompleteRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.COMPLETE_RIDE;
    }

    @Override
    public CompleteRideContext create(CompleteRideCommand command) {
        return new CompleteRideContext(command);
    }
}

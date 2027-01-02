package com.ridepulse.api.pipeline.ride.start;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class StartRideContextFactory implements IContextFactory<StartRideCommand, StartRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.START_RIDE;
    }

    @Override
    public StartRideContext create(StartRideCommand command) {
        return new StartRideContext(command);
    }
}

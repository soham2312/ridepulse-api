package com.ridepulse.api.pipeline.ride.create;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class CreateRideContextFactory implements IContextFactory<CreateRideCommand, CreateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.CREATE_RIDE;
    }

    @Override
    public CreateRideContext create(CreateRideCommand command) {
        return new CreateRideContext(command);
    }
}

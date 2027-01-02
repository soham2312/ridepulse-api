package com.ridepulse.api.pipeline.ride.join;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class JoinRideContextFactory implements IContextFactory<JoinRideCommand, JoinRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.JOIN_RIDE;
    }

    @Override
    public JoinRideContext create(JoinRideCommand command) {
        return new JoinRideContext(command);
    }
}

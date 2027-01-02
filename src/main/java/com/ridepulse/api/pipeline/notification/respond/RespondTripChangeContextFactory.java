package com.ridepulse.api.pipeline.notification.respond;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class RespondTripChangeContextFactory
        implements IContextFactory<RespondTripChangeCommand, RespondTripChangeContext> {

    @Override
    public OperationType operationType() {
        return OperationType.RESPOND_TRIP_CHANGE;
    }

    @Override
    public RespondTripChangeContext create(RespondTripChangeCommand command) {
        return new RespondTripChangeContext(command);
    }
}

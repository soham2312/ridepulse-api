package com.ridepulse.api.pipeline.rider.profile;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class UpdateRiderProfileContextFactory
        implements IContextFactory<UpdateRiderProfileCommand, UpdateRiderProfileContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDER_PROFILE;
    }

    @Override
    public UpdateRiderProfileContext create(UpdateRiderProfileCommand command) {
        return new UpdateRiderProfileContext(command);
    }
}

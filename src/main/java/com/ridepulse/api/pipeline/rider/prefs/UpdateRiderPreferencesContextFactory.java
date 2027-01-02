package com.ridepulse.api.pipeline.rider.prefs;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class UpdateRiderPreferencesContextFactory
        implements IContextFactory<UpdateRiderPreferencesCommand, UpdateRiderPreferencesContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDER_PREFERENCES;
    }

    @Override
    public UpdateRiderPreferencesContext create(UpdateRiderPreferencesCommand command) {
        return new UpdateRiderPreferencesContext(command);
    }
}

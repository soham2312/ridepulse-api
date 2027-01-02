package com.ridepulse.api.pipeline.preference.add;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class AddPreferenceOptionContextFactory
        implements IContextFactory<AddPreferenceOptionCommand, AddPreferenceOptionContext> {

    @Override
    public OperationType operationType() {
        return OperationType.ADD_PREFERENCE_OPTION;
    }

    @Override
    public AddPreferenceOptionContext create(AddPreferenceOptionCommand command) {
        return new AddPreferenceOptionContext(command);
    }
}

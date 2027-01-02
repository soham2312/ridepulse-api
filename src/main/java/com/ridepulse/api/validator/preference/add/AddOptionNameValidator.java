package com.ridepulse.api.validator.preference.add;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.preference.add.AddPreferenceOptionContext;
import org.springframework.stereotype.Component;

@Component
public class AddOptionNameValidator implements IValidator<AddPreferenceOptionContext> {

    @Override
    public OperationType operationType() {
        return OperationType.ADD_PREFERENCE_OPTION;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(AddPreferenceOptionContext ctx) {
        if (ctx.trimmedName().isEmpty()) {
            throw new IllegalArgumentException("Option name is required");
        }
        if (ctx.slugifiedCode().isEmpty()) {
            throw new IllegalArgumentException("Option name must contain letters or numbers");
        }
    }
}

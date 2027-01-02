package com.ridepulse.api.validator.preference.add;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.preference.add.AddPreferenceOptionContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class AddOptionCategoryValidator implements IValidator<AddPreferenceOptionContext> {

    @Override
    public OperationType operationType() {
        return OperationType.ADD_PREFERENCE_OPTION;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(AddPreferenceOptionContext ctx) {
        if (ctx.categoryId().isEmpty()) {
            throw new NoSuchElementException("Preference category not found: " + ctx.categoryCode());
        }
    }
}

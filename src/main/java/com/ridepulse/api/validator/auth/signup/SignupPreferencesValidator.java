package com.ridepulse.api.validator.auth.signup;

import com.ridepulse.api.pipeline.auth.signup.CompleteSignupContext;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class SignupPreferencesValidator implements IValidator<CompleteSignupContext> {

    @Override
    public OperationType operationType() {
        return OperationType.COMPLETE_SIGNUP;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void validate(CompleteSignupContext ctx) {
        if (ctx.uniqueOptionIds().isEmpty()) {
            throw new IllegalArgumentException("Please select at least one riding preference");
        }
        if (ctx.activeOptionCount() != ctx.uniqueOptionIds().size()) {
            throw new IllegalArgumentException("One or more preference optionIds are invalid or inactive");
        }
    }
}

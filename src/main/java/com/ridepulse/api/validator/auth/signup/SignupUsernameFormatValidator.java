package com.ridepulse.api.validator.auth.signup;

import com.ridepulse.api.pipeline.auth.signup.CompleteSignupContext;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

@Component
public class SignupUsernameFormatValidator implements IValidator<CompleteSignupContext> {

    @Override
    public OperationType operationType() {
        return OperationType.COMPLETE_SIGNUP;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(CompleteSignupContext ctx) {
        RiderValidator.validateAndNormalizeUsername(ctx.rawUsername());
    }
}

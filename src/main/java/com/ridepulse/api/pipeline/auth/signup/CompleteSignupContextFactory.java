package com.ridepulse.api.pipeline.auth.signup;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class CompleteSignupContextFactory implements IContextFactory<CompleteSignupCommand, CompleteSignupContext> {

    @Override
    public OperationType operationType() {
        return OperationType.COMPLETE_SIGNUP;
    }

    @Override
    public CompleteSignupContext create(CompleteSignupCommand command) {
        return new CompleteSignupContext(command);
    }
}

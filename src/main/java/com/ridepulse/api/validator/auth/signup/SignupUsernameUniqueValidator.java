package com.ridepulse.api.validator.auth.signup;

import com.ridepulse.api.pipeline.auth.signup.CompleteSignupContext;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class SignupUsernameUniqueValidator implements IValidator<CompleteSignupContext> {

    @Override
    public OperationType operationType() {
        return OperationType.COMPLETE_SIGNUP;
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public void validate(CompleteSignupContext ctx) {
        if (ctx.isUsernameTaken()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
        }
    }
}

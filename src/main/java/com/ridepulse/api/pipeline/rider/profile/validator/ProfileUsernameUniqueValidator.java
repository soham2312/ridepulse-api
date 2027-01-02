package com.ridepulse.api.pipeline.rider.profile.validator;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Step 4 (order 40) validator for {@link OperationType#UPDATE_RIDER_PROFILE}:
 * enforces handle uniqueness across riders.
 */
@Component
public class ProfileUsernameUniqueValidator implements IValidator<UpdateRiderProfileContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDER_PROFILE;
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public void validate(UpdateRiderProfileContext ctx) {
        if (ctx.isUsernameTaken()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
        }
    }
}

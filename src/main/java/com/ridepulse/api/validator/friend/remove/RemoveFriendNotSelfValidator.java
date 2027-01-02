package com.ridepulse.api.validator.friend.remove;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.friend.remove.RemoveFriendContext;
import org.springframework.stereotype.Component;

@Component
public class RemoveFriendNotSelfValidator implements IValidator<RemoveFriendContext> {

    @Override
    public OperationType operationType() {
        return OperationType.REMOVE_FRIEND;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(RemoveFriendContext ctx) {
        if (ctx.targetRiderId() == null || ctx.targetRiderId().equals(ctx.callerRiderId())) {
            throw new IllegalArgumentException("You cannot remove or block yourself");
        }
    }
}

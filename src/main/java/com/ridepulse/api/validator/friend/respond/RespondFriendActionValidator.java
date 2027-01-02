package com.ridepulse.api.validator.friend.respond;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.friend.respond.RespondFriendRequestContext;
import org.springframework.stereotype.Component;

@Component
public class RespondFriendActionValidator implements IValidator<RespondFriendRequestContext> {

    @Override
    public OperationType operationType() {
        return OperationType.RESPOND_FRIEND_REQUEST;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(RespondFriendRequestContext ctx) {
        String action = ctx.normalizedAction();
        if (!"ACCEPT".equals(action) && !"DECLINE".equals(action)) {
            throw new IllegalArgumentException("Action must be ACCEPT or DECLINE");
        }
        if (ctx.targetRiderId() == null || ctx.targetRiderId().equals(ctx.callerRiderId())) {
            throw new IllegalArgumentException("Invalid target rider");
        }
    }
}

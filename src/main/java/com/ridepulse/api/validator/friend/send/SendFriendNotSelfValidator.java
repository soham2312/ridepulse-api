package com.ridepulse.api.validator.friend.send;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.friend.send.SendFriendRequestContext;
import org.springframework.stereotype.Component;

@Component
public class SendFriendNotSelfValidator implements IValidator<SendFriendRequestContext> {

    @Override
    public OperationType operationType() {
        return OperationType.SEND_FRIEND_REQUEST;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(SendFriendRequestContext ctx) {
        if (ctx.targetRiderId() == null || ctx.targetRiderId().equals(ctx.callerRiderId())) {
            throw new IllegalArgumentException("You cannot send a friend request to yourself");
        }
    }
}

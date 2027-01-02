package com.ridepulse.api.validator.friend.send;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.friend.send.SendFriendRequestContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class SendFriendTargetExistsValidator implements IValidator<SendFriendRequestContext> {

    @Override
    public OperationType operationType() {
        return OperationType.SEND_FRIEND_REQUEST;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(SendFriendRequestContext ctx) {
        if (ctx.targetRider().isEmpty()) {
            throw new NoSuchElementException("Rider not found");
        }
    }
}

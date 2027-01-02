package com.ridepulse.api.validator.friend.respond;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.friend.respond.RespondFriendRequestContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class RespondFriendTargetExistsValidator implements IValidator<RespondFriendRequestContext> {

    @Override
    public OperationType operationType() {
        return OperationType.RESPOND_FRIEND_REQUEST;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(RespondFriendRequestContext ctx) {
        if (ctx.targetRider().isEmpty()) {
            throw new NoSuchElementException("Rider not found");
        }
    }
}

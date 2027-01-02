package com.ridepulse.api.pipeline.friend.respond;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class RespondFriendRequestContextFactory
        implements IContextFactory<RespondFriendRequestCommand, RespondFriendRequestContext> {

    @Override
    public OperationType operationType() {
        return OperationType.RESPOND_FRIEND_REQUEST;
    }

    @Override
    public RespondFriendRequestContext create(RespondFriendRequestCommand command) {
        return new RespondFriendRequestContext(command);
    }
}

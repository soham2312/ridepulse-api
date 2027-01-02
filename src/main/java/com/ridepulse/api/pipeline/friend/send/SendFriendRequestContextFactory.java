package com.ridepulse.api.pipeline.friend.send;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class SendFriendRequestContextFactory
        implements IContextFactory<SendFriendRequestCommand, SendFriendRequestContext> {

    @Override
    public OperationType operationType() {
        return OperationType.SEND_FRIEND_REQUEST;
    }

    @Override
    public SendFriendRequestContext create(SendFriendRequestCommand command) {
        return new SendFriendRequestContext(command);
    }
}

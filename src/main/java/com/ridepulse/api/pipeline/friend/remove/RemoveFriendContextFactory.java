package com.ridepulse.api.pipeline.friend.remove;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class RemoveFriendContextFactory
        implements IContextFactory<RemoveFriendCommand, RemoveFriendContext> {

    @Override
    public OperationType operationType() {
        return OperationType.REMOVE_FRIEND;
    }

    @Override
    public RemoveFriendContext create(RemoveFriendCommand command) {
        return new RemoveFriendContext(command);
    }
}

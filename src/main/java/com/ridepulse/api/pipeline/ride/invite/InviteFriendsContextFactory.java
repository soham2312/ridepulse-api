package com.ridepulse.api.pipeline.ride.invite;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class InviteFriendsContextFactory
        implements IContextFactory<InviteFriendsCommand, InviteFriendsContext> {

    @Override
    public OperationType operationType() {
        return OperationType.INVITE_FRIENDS_TO_RIDE;
    }

    @Override
    public InviteFriendsContext create(InviteFriendsCommand command) {
        return new InviteFriendsContext(command);
    }
}

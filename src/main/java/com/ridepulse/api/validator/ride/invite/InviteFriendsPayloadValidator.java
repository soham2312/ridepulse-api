package com.ridepulse.api.validator.ride.invite;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.invite.InviteFriendsContext;
import org.springframework.stereotype.Component;

@Component
public class InviteFriendsPayloadValidator implements IValidator<InviteFriendsContext> {

    @Override
    public OperationType operationType() {
        return OperationType.INVITE_FRIENDS_TO_RIDE;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(InviteFriendsContext ctx) {
        if (ctx.requestedFriendIds().isEmpty()) {
            throw new IllegalArgumentException("Select at least one friend to invite");
        }
        if (ctx.requestedFriendIds().size() > 25) {
            throw new IllegalArgumentException("Cannot invite more than 25 friends at once");
        }
        for (Long friendId : ctx.requestedFriendIds()) {
            if (!ctx.acceptedFriendIds().contains(friendId)) {
                throw new IllegalArgumentException("You can only invite accepted friends to a trip");
            }
        }
    }
}

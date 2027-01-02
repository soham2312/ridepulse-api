package com.ridepulse.api.validator.friend.respond;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.friend.respond.RespondFriendRequestContext;
import com.ridepulse.api.repository.FriendRepository.FriendshipRow;
import org.springframework.stereotype.Component;

@Component
public class RespondFriendPendingIncomingValidator implements IValidator<RespondFriendRequestContext> {

    @Override
    public OperationType operationType() {
        return OperationType.RESPOND_FRIEND_REQUEST;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void validate(RespondFriendRequestContext ctx) {
        if (ctx.existingPair().isEmpty()) {
            throw new IllegalArgumentException("No incoming friend request from this rider");
        }
        FriendshipRow row = ctx.existingPair().get();
        if (!"PENDING".equals(row.status()) || row.requesterRiderId().equals(ctx.callerRiderId())) {
            throw new IllegalArgumentException("No incoming friend request from this rider");
        }
    }
}

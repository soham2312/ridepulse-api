package com.ridepulse.api.validator.friend.send;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.friend.send.SendFriendRequestContext;
import com.ridepulse.api.repository.FriendRepository.FriendshipRow;
import org.springframework.stereotype.Component;

@Component
public class SendFriendNotBlockedOrDuplicateValidator implements IValidator<SendFriendRequestContext> {

    @Override
    public OperationType operationType() {
        return OperationType.SEND_FRIEND_REQUEST;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void validate(SendFriendRequestContext ctx) {
        if (ctx.existingPair().isEmpty()) {
            return;
        }
        FriendshipRow row = ctx.existingPair().get();
        if ("BLOCKED".equals(row.status())) {
            throw new IllegalArgumentException("Cannot send a friend request to this rider");
        }
        if ("ACCEPTED".equals(row.status())) {
            throw new IllegalArgumentException("You are already friends with this rider");
        }
        if ("PENDING".equals(row.status()) && row.requesterRiderId().equals(ctx.callerRiderId())) {
            throw new IllegalArgumentException("Friend request already sent");
        }
    }
}

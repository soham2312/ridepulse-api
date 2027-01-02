package com.ridepulse.api.validator.friend.remove;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.friend.remove.RemoveFriendContext;
import com.ridepulse.api.repository.FriendRepository.FriendshipRow;
import org.springframework.stereotype.Component;

@Component
public class RemoveFriendBlockPermissionValidator implements IValidator<RemoveFriendContext> {

    @Override
    public OperationType operationType() {
        return OperationType.REMOVE_FRIEND;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void validate(RemoveFriendContext ctx) {
        if (ctx.isBlock() || ctx.existingPair().isEmpty()) {
            return;
        }
        FriendshipRow row = ctx.existingPair().get();
        if ("BLOCKED".equals(row.status()) && !row.requesterRiderId().equals(ctx.callerRiderId())) {
            throw new IllegalArgumentException("Cannot unblock a relationship blocked by the other rider");
        }
    }
}

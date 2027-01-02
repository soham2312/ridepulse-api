package com.ridepulse.api.pipeline.friend.respond.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.friend.respond.RespondFriendRequestContext;
import com.ridepulse.api.repository.FriendRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteRespondFriendRequestStep implements IPipelineStep<RespondFriendRequestContext> {

    private final FriendRepository friendRepository;

    public WriteRespondFriendRequestStep(FriendRepository friendRepository) {
        this.friendRepository = friendRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.RESPOND_FRIEND_REQUEST);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(RespondFriendRequestContext ctx) {
        if (ctx.isAccept()) {
            friendRepository.acceptFriendship(ctx.callerRiderId(), ctx.targetRiderId());
        } else {
            friendRepository.deleteFriendship(ctx.callerRiderId(), ctx.targetRiderId());
        }
    }
}

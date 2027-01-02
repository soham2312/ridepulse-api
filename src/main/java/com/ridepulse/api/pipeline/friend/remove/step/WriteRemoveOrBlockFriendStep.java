package com.ridepulse.api.pipeline.friend.remove.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.friend.remove.RemoveFriendContext;
import com.ridepulse.api.repository.FriendRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteRemoveOrBlockFriendStep implements IPipelineStep<RemoveFriendContext> {

    private final FriendRepository friendRepository;

    public WriteRemoveOrBlockFriendStep(FriendRepository friendRepository) {
        this.friendRepository = friendRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.REMOVE_FRIEND);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(RemoveFriendContext ctx) {
        if (ctx.isBlock()) {
            friendRepository.upsertBlocked(ctx.callerRiderId(), ctx.targetRiderId(), ctx.callerRiderId());
        } else {
            friendRepository.deleteFriendship(ctx.callerRiderId(), ctx.targetRiderId());
        }
    }
}

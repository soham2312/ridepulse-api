package com.ridepulse.api.pipeline.friend.remove.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.friend.remove.RemoveFriendContext;
import com.ridepulse.api.repository.FriendRepository;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReadRemoveFriendDataStep implements IPipelineStep<RemoveFriendContext> {

    private final RiderRepository riderRepository;
    private final FriendRepository friendRepository;

    public ReadRemoveFriendDataStep(RiderRepository riderRepository, FriendRepository friendRepository) {
        this.riderRepository = riderRepository;
        this.friendRepository = friendRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.REMOVE_FRIEND);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(RemoveFriendContext ctx) {
        if (ctx.targetRiderId() != null) {
            ctx.setTargetRider(riderRepository.findById(ctx.targetRiderId()));
            ctx.setExistingPair(friendRepository.findPair(ctx.callerRiderId(), ctx.targetRiderId()));
        }
    }
}

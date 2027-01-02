package com.ridepulse.api.pipeline.friend.respond.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.friend.respond.RespondFriendRequestContext;
import com.ridepulse.api.repository.FriendRepository;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReadRespondFriendDataStep implements IPipelineStep<RespondFriendRequestContext> {

    private final RiderRepository riderRepository;
    private final FriendRepository friendRepository;

    public ReadRespondFriendDataStep(RiderRepository riderRepository, FriendRepository friendRepository) {
        this.riderRepository = riderRepository;
        this.friendRepository = friendRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.RESPOND_FRIEND_REQUEST);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(RespondFriendRequestContext ctx) {
        ctx.setCallerRider(riderRepository.findById(ctx.callerRiderId()));
        if (ctx.targetRiderId() != null) {
            ctx.setTargetRider(riderRepository.findById(ctx.targetRiderId()));
            ctx.setExistingPair(friendRepository.findPair(ctx.callerRiderId(), ctx.targetRiderId()));
        }
    }
}

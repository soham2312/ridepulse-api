package com.ridepulse.api.pipeline.friend.send.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.friend.send.SendFriendRequestContext;
import com.ridepulse.api.repository.FriendRepository;
import com.ridepulse.api.repository.FriendRepository.FriendshipRow;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
public class WriteSendFriendRequestStep implements IPipelineStep<SendFriendRequestContext> {

    private final FriendRepository friendRepository;

    public WriteSendFriendRequestStep(FriendRepository friendRepository) {
        this.friendRepository = friendRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.SEND_FRIEND_REQUEST);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(SendFriendRequestContext ctx) {
        Optional<FriendshipRow> pairOpt = ctx.existingPair();
        if (pairOpt.isPresent()
                && "PENDING".equals(pairOpt.get().status())
                && !pairOpt.get().requesterRiderId().equals(ctx.callerRiderId())) {
            friendRepository.acceptFriendship(ctx.callerRiderId(), ctx.targetRiderId());
            ctx.setAutoAccepted(true);
            return;
        }
        friendRepository.insertPendingRequest(ctx.callerRiderId(), ctx.targetRiderId(), ctx.callerRiderId());
        ctx.setAutoAccepted(false);
    }
}

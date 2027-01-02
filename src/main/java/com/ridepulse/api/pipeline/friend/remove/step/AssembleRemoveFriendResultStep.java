package com.ridepulse.api.pipeline.friend.remove.step;

import com.ridepulse.api.dto.ApiDtos.FriendshipStatusResponse;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.friend.remove.RemoveFriendContext;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class AssembleRemoveFriendResultStep implements IPipelineStep<RemoveFriendContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.REMOVE_FRIEND);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(RemoveFriendContext ctx) {
        ctx.setResult(new FriendshipStatusResponse(
                ctx.targetRiderId(),
                ctx.isBlock() ? "BLOCKED" : "NONE"
        ));
    }
}

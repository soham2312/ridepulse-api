package com.ridepulse.api.pipeline.friend.send.step;

import com.ridepulse.api.dto.ApiDtos.FriendshipStatusResponse;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.friend.send.SendFriendRequestContext;
import com.ridepulse.api.service.NotificationSseHub;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Set;

@Component
public class AssembleSendFriendResultStep implements IPipelineStep<SendFriendRequestContext> {

    private final NotificationSseHub notificationSseHub;

    public AssembleSendFriendResultStep(NotificationSseHub notificationSseHub) {
        this.notificationSseHub = notificationSseHub;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.SEND_FRIEND_REQUEST);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(SendFriendRequestContext ctx) {
        NotificationDto alert = ctx.createdNotification();
        if (alert != null) {
            Runnable push = () -> notificationSseHub.pushNotification(ctx.targetRiderId(), alert);
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        push.run();
                    }
                });
            } else {
                push.run();
            }
        }
        ctx.setResult(new FriendshipStatusResponse(
                ctx.targetRiderId(),
                ctx.isAutoAccepted() ? "FRIENDS" : "PENDING_SENT"
        ));
    }
}

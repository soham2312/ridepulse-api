package com.ridepulse.api.pipeline.ride.invite.step;

import com.ridepulse.api.dto.ApiDtos.InviteFriendsResponse;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.invite.InviteFriendsContext;
import com.ridepulse.api.service.NotificationSseHub;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Set;

@Component
public class AssembleInviteFriendsResultStep implements IPipelineStep<InviteFriendsContext> {

    private final NotificationSseHub notificationSseHub;

    public AssembleInviteFriendsResultStep(NotificationSseHub notificationSseHub) {
        this.notificationSseHub = notificationSseHub;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.INVITE_FRIENDS_TO_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(InviteFriendsContext ctx) {
        List<NotificationDto> invites = List.copyOf(ctx.createdInvites());
        if (!invites.isEmpty()) {
            Runnable push = () -> {
                for (NotificationDto invite : invites) {
                    notificationSseHub.pushNotification(invite.recipientRiderId(), invite);
                }
            };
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
        ctx.setResult(new InviteFriendsResponse(ctx.rideId(), invites.size()));
    }
}

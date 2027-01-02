package com.ridepulse.api.pipeline.friend.send.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.friend.send.SendFriendRequestContext;
import com.ridepulse.api.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteSendFriendNotificationStep implements IPipelineStep<SendFriendRequestContext> {

    private final NotificationRepository notificationRepository;

    public WriteSendFriendNotificationStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.SEND_FRIEND_REQUEST);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_SECONDARY;
    }

    @Override
    public void execute(SendFriendRequestContext ctx) {
        RiderSummaryDto actor = ctx.callerRider().orElse(null);
        if (actor == null) {
            return;
        }
        String display = (actor.displayName() != null && !actor.displayName().isBlank())
                ? "@" + actor.username() + " (" + actor.displayName() + ")"
                : "@" + actor.username();

        if (ctx.isAutoAccepted()) {
            notificationRepository.markFriendRequestsFromActorRead(ctx.callerRiderId(), ctx.targetRiderId());
            NotificationDto accepted = notificationRepository.insertRiderFriendNotification(
                    ctx.targetRiderId(),
                    ctx.callerRiderId(),
                    actor.username(),
                    actor.displayName(),
                    "FRIEND_REQUEST_ACCEPTED",
                    "Friend request accepted",
                    display + " is now connected with you as a riding friend."
            );
            ctx.setCreatedNotification(accepted);
            return;
        }

        NotificationDto reqAlert = notificationRepository.insertRiderFriendNotification(
                ctx.targetRiderId(),
                ctx.callerRiderId(),
                actor.username(),
                actor.displayName(),
                "FRIEND_REQUEST_RECEIVED",
                "Friend request from @" + actor.username(),
                display + " wants to connect and share pack trips with you."
        );
        ctx.setCreatedNotification(reqAlert);
    }
}

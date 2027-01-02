package com.ridepulse.api.pipeline.friend.respond.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.friend.respond.RespondFriendRequestContext;
import com.ridepulse.api.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteRespondFriendNotificationStep implements IPipelineStep<RespondFriendRequestContext> {

    private final NotificationRepository notificationRepository;

    public WriteRespondFriendNotificationStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.RESPOND_FRIEND_REQUEST);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_SECONDARY;
    }

    @Override
    public void execute(RespondFriendRequestContext ctx) {
        notificationRepository.markFriendRequestsFromActorRead(ctx.callerRiderId(), ctx.targetRiderId());
        if (!ctx.isAccept()) {
            return;
        }
        RiderSummaryDto actor = ctx.callerRider().orElse(null);
        if (actor == null) {
            return;
        }
        String display = (actor.displayName() != null && !actor.displayName().isBlank())
                ? "@" + actor.username() + " (" + actor.displayName() + ")"
                : "@" + actor.username();
        NotificationDto alert = notificationRepository.insertRiderFriendNotification(
                ctx.targetRiderId(),
                ctx.callerRiderId(),
                actor.username(),
                actor.displayName(),
                "FRIEND_REQUEST_ACCEPTED",
                "Friend request accepted by @" + actor.username(),
                display + " accepted your friend request."
        );
        ctx.setCreatedAcceptedNotification(alert);
    }
}

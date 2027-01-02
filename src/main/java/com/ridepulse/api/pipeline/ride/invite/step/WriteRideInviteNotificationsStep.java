package com.ridepulse.api.pipeline.ride.invite.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.invite.InviteFriendsContext;
import com.ridepulse.api.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteRideInviteNotificationsStep implements IPipelineStep<InviteFriendsContext> {

    private final NotificationRepository notificationRepository;

    public WriteRideInviteNotificationsStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.INVITE_FRIENDS_TO_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(InviteFriendsContext ctx) {
        RideSummaryDto ride = ctx.existingRide().orElseThrow();
        RiderSummaryDto actor = ctx.callerRider().orElseThrow();
        String display = (actor.displayName() != null && !actor.displayName().isBlank())
                ? "@" + actor.username() + " (" + actor.displayName() + ")"
                : "@" + actor.username();

        for (Long friendId : ctx.requestedFriendIds()) {
            if (ctx.alreadyJoinedRiderIds().contains(friendId)) {
                continue;
            }
            NotificationDto invite = notificationRepository.insertRideInviteNotification(
                    friendId,
                    ctx.callerRiderId(),
                    actor.username(),
                    actor.displayName(),
                    ride.id(),
                    ride.title(),
                    "Trip invite: " + ride.title(),
                    display + " invited you to join \"" + ride.title() + "\"."
            );
            ctx.createdInvites().add(invite);
        }
    }
}

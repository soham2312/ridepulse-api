package com.ridepulse.api.pipeline.ride.leave.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.leave.LeaveRideContext;
import com.ridepulse.api.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteLeaveRideHostNotificationStep implements IPipelineStep<LeaveRideContext> {

    private final NotificationRepository notificationRepository;

    public WriteLeaveRideHostNotificationStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.LEAVE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_SECONDARY;
    }

    @Override
    public void execute(LeaveRideContext ctx) {
        if (!ctx.isLeftNow()) {
            return;
        }
        RideSummaryDto ride = ctx.existingRide().orElse(null);
        RiderSummaryDto actor = ctx.callerRider().orElse(null);
        if (ride == null || actor == null || ride.creatorId().equals(ctx.callerRiderId())) {
            return;
        }
        String display = (actor.displayName() != null && !actor.displayName().isBlank())
                ? "@" + actor.username() + " (" + actor.displayName() + ")"
                : "@" + actor.username();
        NotificationDto alert = notificationRepository.insertHostMembershipNotification(
                ride.creatorId(),
                ctx.callerRiderId(),
                actor.username(),
                actor.displayName(),
                ride.id(),
                ride.title(),
                "RIDER_LEFT",
                "Rider left: " + ride.title(),
                display + " left your trip."
        );
        ctx.setCreatedHostLeaveAlert(alert);
    }
}

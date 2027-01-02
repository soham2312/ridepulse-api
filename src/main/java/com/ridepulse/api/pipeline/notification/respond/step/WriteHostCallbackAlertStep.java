package com.ridepulse.api.pipeline.notification.respond.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.NotificationRepository.NotificationLookupRow;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteHostCallbackAlertStep implements IPipelineStep<RespondTripChangeContext> {

    private final NotificationRepository notificationRepository;

    public WriteHostCallbackAlertStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.RESPOND_TRIP_CHANGE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_SECONDARY;
    }

    @Override
    public void execute(RespondTripChangeContext ctx) {
        if (!ctx.shouldNotifyHostCallback()) {
            return;
        }
        NotificationLookupRow notif = ctx.targetNotification().orElseThrow();
        RiderSummaryDto rider = ctx.callerRider().orElseThrow();
        NotificationDto hostAlert = notificationRepository.insertHostCallbackNotification(
                notif.rideCreatorId(),
                ctx.callerRiderId(),
                rider.username(),
                rider.displayName(),
                notif.rideId(),
                notif.rideTitle(),
                notif.changeEventId(),
                ctx.hostCallbackTitle(),
                ctx.hostCallbackMessage(),
                ctx.trimmedCallbackPhone(),
                ctx.trimmedCallbackNote()
        );
        ctx.setCreatedHostCallbackAlert(hostAlert);
    }
}

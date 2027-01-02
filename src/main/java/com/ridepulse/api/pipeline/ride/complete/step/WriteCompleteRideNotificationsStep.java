package com.ridepulse.api.pipeline.ride.complete.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.complete.CompleteRideContext;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class WriteCompleteRideNotificationsStep implements IPipelineStep<CompleteRideContext> {

    private final NotificationRepository notificationRepository;

    public WriteCompleteRideNotificationsStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.COMPLETE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_SECONDARY;
    }

    @Override
    public void execute(CompleteRideContext ctx) {
        ExistingRideRow ride = ctx.existingRide().orElseThrow();
        Integer finalKm = ctx.actualDistanceKm() != null ? ctx.actualDistanceKm() : ride.distanceKm();
        String kmClause = finalKm != null ? " (" + finalKm + " km logged)" : "";
        String noteClause = ctx.completionNote() != null
                ? " Host wrap-up: \"" + ctx.completionNote() + "\""
                : "";

        List<NotificationDto> alerts = notificationRepository.insertFanOutNotificationsBatch(
                ride.id(),
                ride.title(),
                null,
                ctx.callerRiderId(),
                ride.hostUsername(),
                ride.hostDisplayName(),
                "TRIP_COMPLETED",
                "Trip Completed: " + ride.title(),
                "@" + ride.hostUsername() + " marked this trip completed" + kmClause + "." + noteClause,
                ctx.completionNote(),
                null,
                List.of(),
                "NONE"
        );
        ctx.setCreatedNotifications(alerts);
    }
}

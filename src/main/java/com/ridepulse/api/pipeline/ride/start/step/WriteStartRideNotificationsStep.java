package com.ridepulse.api.pipeline.ride.start.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.start.StartRideContext;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class WriteStartRideNotificationsStep implements IPipelineStep<StartRideContext> {

    private final NotificationRepository notificationRepository;

    public WriteStartRideNotificationsStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.START_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_SECONDARY;
    }

    @Override
    public void execute(StartRideContext ctx) {
        ExistingRideRow ride = ctx.existingRide().orElseThrow();
        List<NotificationDto> alerts = notificationRepository.insertFanOutNotificationsBatch(
                ride.id(),
                ride.title(),
                null,
                ctx.callerRiderId(),
                ride.hostUsername(),
                ride.hostDisplayName(),
                "TRIP_STARTED",
                "Pack Rolling: " + ride.title(),
                "@" + ride.hostUsername() + " started the ride — wheels up!",
                null,
                ride.hostPhone(),
                List.of(),
                "NONE"
        );
        ctx.setCreatedNotifications(alerts);
    }
}

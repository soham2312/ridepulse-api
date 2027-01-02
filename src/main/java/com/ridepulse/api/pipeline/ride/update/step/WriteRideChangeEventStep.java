package com.ridepulse.api.pipeline.ride.update.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import com.ridepulse.api.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteRideChangeEventStep implements IPipelineStep<UpdateRideContext> {

    private final NotificationRepository notificationRepository;

    public WriteRideChangeEventStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_QUATERNARY;
    }

    @Override
    public void execute(UpdateRideContext ctx) {
        if (!ctx.shouldFanOutNotifications()) {
            return;
        }
        Long eventId = notificationRepository.insertRideChangeEvent(
                ctx.rideId(),
                ctx.callerRiderId(),
                ctx.notificationChangeType(),
                ctx.trimmedHostNote(),
                ctx.fieldChanges()
        );
        ctx.setCreatedChangeEventId(eventId);
    }
}

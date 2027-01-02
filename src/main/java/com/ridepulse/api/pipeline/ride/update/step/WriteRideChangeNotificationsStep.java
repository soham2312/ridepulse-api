package com.ridepulse.api.pipeline.ride.update.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class WriteRideChangeNotificationsStep implements IPipelineStep<UpdateRideContext> {

    private final NotificationRepository notificationRepository;

    public WriteRideChangeNotificationsStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_QUINARY;
    }

    @Override
    public void execute(UpdateRideContext ctx) {
        if (!ctx.shouldFanOutNotifications() || ctx.createdChangeEventId() == null) {
            return;
        }
        ExistingRideRow existing = ctx.existingRide().orElseThrow();
        List<NotificationDto> fannedOut = notificationRepository.insertFanOutNotificationsBatch(
                ctx.rideId(),
                ctx.targetTitle(),
                ctx.createdChangeEventId(),
                ctx.callerRiderId(),
                existing.hostUsername(),
                existing.hostDisplayName(),
                ctx.notificationChangeType(),
                ctx.notificationTitle(),
                ctx.notificationMessage(),
                ctx.trimmedHostNote(),
                ctx.targetHostPhone(),
                ctx.fieldChanges(),
                ctx.notificationInitialAgreementStatus()
        );
        ctx.setFannedOutNotifications(fannedOut);
    }
}

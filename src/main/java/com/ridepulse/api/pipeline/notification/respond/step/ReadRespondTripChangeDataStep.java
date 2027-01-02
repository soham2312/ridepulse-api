package com.ridepulse.api.pipeline.notification.respond.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReadRespondTripChangeDataStep implements IPipelineStep<RespondTripChangeContext> {

    private final NotificationRepository notificationRepository;
    private final RiderRepository riderRepository;

    public ReadRespondTripChangeDataStep(
            NotificationRepository notificationRepository,
            RiderRepository riderRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.riderRepository = riderRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.RESPOND_TRIP_CHANGE);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(RespondTripChangeContext ctx) {
        ctx.setTargetNotification(notificationRepository.findNotificationForResponse(ctx.notificationId()));
        ctx.setCallerRider(riderRepository.findById(ctx.callerRiderId()));
    }
}

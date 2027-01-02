package com.ridepulse.api.pipeline.notification.respond.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import com.ridepulse.api.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteNotificationAgreementStep implements IPipelineStep<RespondTripChangeContext> {

    private final NotificationRepository notificationRepository;

    public WriteNotificationAgreementStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.RESPOND_TRIP_CHANGE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(RespondTripChangeContext ctx) {
        notificationRepository.updateNotificationAgreementResponse(
                ctx.notificationId(),
                ctx.callerRiderId(),
                ctx.targetAgreementStatus(),
                ctx.shouldNotifyHostCallback() ? ctx.trimmedCallbackPhone() : null,
                ctx.shouldNotifyHostCallback() ? ctx.trimmedCallbackNote() : null
        );
    }
}

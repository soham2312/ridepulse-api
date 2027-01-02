package com.ridepulse.api.pipeline.notification.read.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.notification.read.MarkNotificationReadContext;
import com.ridepulse.api.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReadMarkNotificationDataStep implements IPipelineStep<MarkNotificationReadContext> {

    private final NotificationRepository notificationRepository;

    public ReadMarkNotificationDataStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.MARK_NOTIFICATION_READ);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(MarkNotificationReadContext ctx) {
        ctx.setTargetNotification(notificationRepository.findNotificationForResponse(ctx.notificationId()));
    }
}

package com.ridepulse.api.pipeline.notification.readall.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.notification.readall.MarkAllNotificationsReadContext;
import com.ridepulse.api.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteMarkAllNotificationsReadStep implements IPipelineStep<MarkAllNotificationsReadContext> {

    private final NotificationRepository notificationRepository;

    public WriteMarkAllNotificationsReadStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.MARK_ALL_NOTIFICATIONS_READ);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(MarkAllNotificationsReadContext ctx) {
        ctx.setUpdatedCount(notificationRepository.markAllNotificationsRead(ctx.callerRiderId()));
    }
}

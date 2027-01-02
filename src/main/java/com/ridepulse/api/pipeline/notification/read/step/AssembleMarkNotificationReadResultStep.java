package com.ridepulse.api.pipeline.notification.read.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.notification.read.MarkNotificationReadContext;
import com.ridepulse.api.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;
import java.util.Set;

@Component
public class AssembleMarkNotificationReadResultStep implements IPipelineStep<MarkNotificationReadContext> {

    private final NotificationRepository notificationRepository;

    public AssembleMarkNotificationReadResultStep(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.MARK_NOTIFICATION_READ);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(MarkNotificationReadContext ctx) {
        NotificationDto dto = notificationRepository
                .findNotificationDtoById(ctx.notificationId(), ctx.callerRiderId())
                .orElseThrow(() -> new NoSuchElementException("Notification not found"));
        ctx.setResult(dto);
    }
}

package com.ridepulse.api.pipeline.notification.read;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class MarkNotificationReadContextFactory
        implements IContextFactory<MarkNotificationReadCommand, MarkNotificationReadContext> {

    @Override
    public OperationType operationType() {
        return OperationType.MARK_NOTIFICATION_READ;
    }

    @Override
    public MarkNotificationReadContext create(MarkNotificationReadCommand command) {
        return new MarkNotificationReadContext(command);
    }
}

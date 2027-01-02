package com.ridepulse.api.pipeline.notification.readall;

import com.ridepulse.api.pipeline.core.IContextFactory;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.stereotype.Component;

@Component
public class MarkAllNotificationsReadContextFactory
        implements IContextFactory<MarkAllNotificationsReadCommand, MarkAllNotificationsReadContext> {

    @Override
    public OperationType operationType() {
        return OperationType.MARK_ALL_NOTIFICATIONS_READ;
    }

    @Override
    public MarkAllNotificationsReadContext create(MarkAllNotificationsReadCommand command) {
        return new MarkAllNotificationsReadContext(command);
    }
}

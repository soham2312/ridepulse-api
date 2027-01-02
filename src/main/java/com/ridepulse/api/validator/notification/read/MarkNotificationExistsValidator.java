package com.ridepulse.api.validator.notification.read;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.notification.read.MarkNotificationReadContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class MarkNotificationExistsValidator implements IValidator<MarkNotificationReadContext> {

    @Override
    public OperationType operationType() {
        return OperationType.MARK_NOTIFICATION_READ;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(MarkNotificationReadContext ctx) {
        if (ctx.targetNotification().isEmpty()) {
            throw new NoSuchElementException("Notification not found");
        }
    }
}

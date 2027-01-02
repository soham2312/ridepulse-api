package com.ridepulse.api.validator.notification.read;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.notification.read.MarkNotificationReadContext;
import com.ridepulse.api.repository.NotificationRepository.NotificationLookupRow;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class MarkNotificationOwnerValidator implements IValidator<MarkNotificationReadContext> {

    @Override
    public OperationType operationType() {
        return OperationType.MARK_NOTIFICATION_READ;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(MarkNotificationReadContext ctx) {
        NotificationLookupRow row = ctx.targetNotification().orElseThrow();
        if (!row.recipientRiderId().equals(ctx.callerRiderId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only mark your own notifications as read"
            );
        }
    }
}

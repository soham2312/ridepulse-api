package com.ridepulse.api.validator.notification.respond;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import com.ridepulse.api.repository.NotificationRepository.NotificationLookupRow;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class RespondNotificationOwnerValidator implements IValidator<RespondTripChangeContext> {

    @Override
    public OperationType operationType() {
        return OperationType.RESPOND_TRIP_CHANGE;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(RespondTripChangeContext ctx) {
        NotificationLookupRow notif = ctx.targetNotification().orElseThrow();
        if (!notif.recipientRiderId().equals(ctx.callerRiderId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only respond to your own trip notifications"
            );
        }
    }
}

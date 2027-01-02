package com.ridepulse.api.validator.notification.respond;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class RespondNotificationExistsValidator implements IValidator<RespondTripChangeContext> {

    @Override
    public OperationType operationType() {
        return OperationType.RESPOND_TRIP_CHANGE;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(RespondTripChangeContext ctx) {
        if (ctx.targetNotification().isEmpty()) {
            throw new NoSuchElementException("Notification not found");
        }
        if (ctx.callerRider().isEmpty()) {
            throw new NoSuchElementException("Rider not found");
        }
    }
}

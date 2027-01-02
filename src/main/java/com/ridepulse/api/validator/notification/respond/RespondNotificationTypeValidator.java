package com.ridepulse.api.validator.notification.respond;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import com.ridepulse.api.repository.NotificationRepository.NotificationLookupRow;
import org.springframework.stereotype.Component;

@Component
public class RespondNotificationTypeValidator implements IValidator<RespondTripChangeContext> {

    @Override
    public OperationType operationType() {
        return OperationType.RESPOND_TRIP_CHANGE;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void validate(RespondTripChangeContext ctx) {
        NotificationLookupRow notif = ctx.targetNotification().orElseThrow();
        if (!"TRIP_UPDATED".equals(notif.type())) {
            throw new IllegalArgumentException(
                    "Only trip-update notifications accept agreement or callback responses"
            );
        }
    }
}

package com.ridepulse.api.validator.notification.respond;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class RespondNotificationActionValidator implements IValidator<RespondTripChangeContext> {

    private static final Set<String> ALLOWED_ACTIONS = Set.of("AGREE", "REQUEST_CALLBACK");

    @Override
    public OperationType operationType() {
        return OperationType.RESPOND_TRIP_CHANGE;
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public void validate(RespondTripChangeContext ctx) {
        if (!ALLOWED_ACTIONS.contains(ctx.normalizedAction())) {
            throw new IllegalArgumentException("action must be either AGREE or REQUEST_CALLBACK");
        }
    }
}

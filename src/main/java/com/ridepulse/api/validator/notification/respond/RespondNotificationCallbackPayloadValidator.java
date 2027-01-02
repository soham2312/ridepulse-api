package com.ridepulse.api.validator.notification.respond;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class RespondNotificationCallbackPayloadValidator implements IValidator<RespondTripChangeContext> {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+()\\-\\s]{7,24}$");

    @Override
    public OperationType operationType() {
        return OperationType.RESPOND_TRIP_CHANGE;
    }

    @Override
    public int order() {
        return 50;
    }

    @Override
    public void validate(RespondTripChangeContext ctx) {
        if (ctx.trimmedCallbackPhone() != null
                && !PHONE_PATTERN.matcher(ctx.trimmedCallbackPhone()).matches()) {
            throw new IllegalArgumentException("callbackPhone must be a valid phone number (7-24 digits)");
        }
        if (ctx.trimmedCallbackNote() != null && ctx.trimmedCallbackNote().length() > 500) {
            throw new IllegalArgumentException("callbackNote must be 500 characters or fewer");
        }
    }
}

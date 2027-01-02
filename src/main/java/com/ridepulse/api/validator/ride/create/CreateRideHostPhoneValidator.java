package com.ridepulse.api.validator.ride.create;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class CreateRideHostPhoneValidator implements IValidator<CreateRideContext> {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+()\\-\\s]{7,24}$");

    @Override
    public OperationType operationType() {
        return OperationType.CREATE_RIDE;
    }

    @Override
    public int order() {
        return 15;
    }

    @Override
    public void validate(CreateRideContext ctx) {
        if (ctx.trimmedHostPhone() != null && !PHONE_PATTERN.matcher(ctx.trimmedHostPhone()).matches()) {
            throw new IllegalArgumentException("hostPhone must be a valid phone number (7-24 digits)");
        }
    }
}

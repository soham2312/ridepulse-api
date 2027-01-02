package com.ridepulse.api.validator.ride.create;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class CreateRideStartTimeValidator implements IValidator<CreateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.CREATE_RIDE;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(CreateRideContext ctx) {
        try {
            Instant.parse(ctx.rawStartTime());
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "startTime must be an ISO-8601 timestamp (e.g. 2027-02-14T05:30:00Z)"
            );
        }
    }
}

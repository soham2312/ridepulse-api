package com.ridepulse.api.validator.ride.update;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class UpdateRideStartTimeValidator implements IValidator<UpdateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDE;
    }

    @Override
    public int order() {
        return 50;
    }

    @Override
    public void validate(UpdateRideContext ctx) {
        String rawStartTime = ctx.request().startTime();
        if (rawStartTime == null) {
            return;
        }
        try {
            Instant.parse(rawStartTime.trim());
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "startTime must be an ISO-8601 timestamp (e.g. 2027-02-14T05:30:00Z)"
            );
        }
    }
}

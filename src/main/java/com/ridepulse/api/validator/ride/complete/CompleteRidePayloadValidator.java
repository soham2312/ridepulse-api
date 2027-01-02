package com.ridepulse.api.validator.ride.complete;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.complete.CompleteRideContext;
import org.springframework.stereotype.Component;

@Component
public class CompleteRidePayloadValidator implements IValidator<CompleteRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.COMPLETE_RIDE;
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public void validate(CompleteRideContext ctx) {
        Integer km = ctx.actualDistanceKm();
        if (km != null && (km < 1 || km > 25_000)) {
            throw new IllegalArgumentException("Actual distance must be between 1 and 25000 km");
        }
        String note = ctx.completionNote();
        if (note != null && note.length() > 500) {
            throw new IllegalArgumentException("Completion note must be 500 characters or fewer");
        }
    }
}

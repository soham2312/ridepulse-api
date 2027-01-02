package com.ridepulse.api.validator.ride.complete;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.complete.CompleteRideContext;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import org.springframework.stereotype.Component;

@Component
public class CompleteRideStatusValidator implements IValidator<CompleteRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.COMPLETE_RIDE;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void validate(CompleteRideContext ctx) {
        ExistingRideRow existing = ctx.existingRide().orElseThrow();
        if (!"planned".equals(existing.status()) && !"active".equals(existing.status())) {
            throw new IllegalArgumentException("Only active or upcoming trips can be marked completed");
        }
    }
}

package com.ridepulse.api.validator.ride.update;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import org.springframework.stereotype.Component;

@Component
public class UpdateRideStatusEditableValidator implements IValidator<UpdateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDE;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void validate(UpdateRideContext ctx) {
        ExistingRideRow existing = ctx.existingRide().orElseThrow();
        if ("completed".equals(existing.status()) || "cancelled".equals(existing.status())) {
            throw new IllegalArgumentException("Completed or cancelled trips cannot be modified");
        }
    }
}

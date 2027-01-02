package com.ridepulse.api.validator.ride.update;

import com.ridepulse.api.dto.ApiDtos.UpdateRideRequest;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import org.springframework.stereotype.Component;

@Component
public class UpdateRideBoundsValidator implements IValidator<UpdateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDE;
    }

    @Override
    public int order() {
        return 60;
    }

    @Override
    public void validate(UpdateRideContext ctx) {
        ExistingRideRow existing = ctx.existingRide().orElseThrow();
        UpdateRideRequest req = ctx.request();

        if (req.maxRiders() != null) {
            if (req.maxRiders() < 2) {
                throw new IllegalArgumentException("maxRiders must be at least 2");
            }
            if (req.maxRiders() < existing.participantCount()) {
                throw new IllegalArgumentException(
                        "maxRiders cannot be lower than current joined rider count ("
                                + existing.participantCount() + ")"
                );
            }
        }
        if (req.distanceKm() != null && req.distanceKm() < 1) {
            throw new IllegalArgumentException("distanceKm must be greater than 0");
        }
    }
}

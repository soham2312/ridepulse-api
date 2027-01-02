package com.ridepulse.api.validator.ride.complete;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.complete.CompleteRideContext;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class CompleteRideHostOnlyValidator implements IValidator<CompleteRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.COMPLETE_RIDE;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(CompleteRideContext ctx) {
        ExistingRideRow existing = ctx.existingRide().orElseThrow();
        if (!existing.creatorId().equals(ctx.callerRiderId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the trip host can mark this ride completed"
            );
        }
    }
}

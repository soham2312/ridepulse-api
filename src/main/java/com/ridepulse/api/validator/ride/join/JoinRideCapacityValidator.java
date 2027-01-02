package com.ridepulse.api.validator.ride.join;

import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.join.JoinRideContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class JoinRideCapacityValidator implements IValidator<JoinRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.JOIN_RIDE;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public void validate(JoinRideContext ctx) {
        RideSummaryDto ride = ctx.existingRide().orElseThrow();
        if (!ride.joinedByMe()
                && ride.maxRiders() != null
                && ride.participantCount() >= ride.maxRiders()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This ride has reached its maximum rider capacity"
            );
        }
    }
}

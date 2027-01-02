package com.ridepulse.api.validator.ride.join;

import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.join.JoinRideContext;
import org.springframework.stereotype.Component;

@Component
public class JoinRideStatusValidator implements IValidator<JoinRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.JOIN_RIDE;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public void validate(JoinRideContext ctx) {
        RideSummaryDto ride = ctx.existingRide().orElseThrow();
        if (!"planned".equals(ride.status()) && !"active".equals(ride.status())) {
            throw new IllegalArgumentException("Only upcoming or ongoing rides can be joined");
        }
    }
}

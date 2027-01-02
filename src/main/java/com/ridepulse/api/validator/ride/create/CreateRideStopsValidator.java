package com.ridepulse.api.validator.ride.create;

import com.ridepulse.api.dto.ApiDtos.CreateRideStopRequest;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class CreateRideStopsValidator implements IValidator<CreateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.CREATE_RIDE;
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public void validate(CreateRideContext ctx) {
        if (ctx.request().stops() == null) {
            return;
        }
        for (CreateRideStopRequest stop : ctx.request().stops()) {
            if (stop == null || stop.name() == null || stop.name().isBlank()) {
                continue;
            }
            if (stop.plannedArrival() != null && !stop.plannedArrival().isBlank()) {
                try {
                    Instant.parse(stop.plannedArrival().trim());
                } catch (Exception ex) {
                    throw new IllegalArgumentException("Stop plannedArrival must be ISO-8601 timestamp");
                }
            }
        }
    }
}

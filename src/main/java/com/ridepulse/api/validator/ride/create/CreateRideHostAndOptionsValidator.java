package com.ridepulse.api.validator.ride.create;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class CreateRideHostAndOptionsValidator implements IValidator<CreateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.CREATE_RIDE;
    }

    @Override
    public int order() {
        return 50;
    }

    @Override
    public void validate(CreateRideContext ctx) {
        if (ctx.hostRider().isEmpty()) {
            throw new NoSuchElementException("Rider not found");
        }
        if (ctx.activeOptionCodes().size() != ctx.uniqueOptionIds().size()) {
            throw new IllegalArgumentException(
                    "One or more preference optionIds are invalid or inactive"
            );
        }
    }
}

package com.ridepulse.api.validator.ride.update;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import org.springframework.stereotype.Component;

@Component
public class UpdateRideOptionsValidator implements IValidator<UpdateRideContext> {

    @Override
    public OperationType operationType() {
        return OperationType.UPDATE_RIDE;
    }

    @Override
    public int order() {
        return 80;
    }

    @Override
    public void validate(UpdateRideContext ctx) {
        if (ctx.uniqueOptionIds() != null
                && ctx.activeOptionCodes().size() != ctx.uniqueOptionIds().size()) {
            throw new IllegalArgumentException(
                    "One or more preference optionIds are invalid or inactive"
            );
        }
    }
}

package com.ridepulse.api.pipeline.ride.leave;

import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.NoSuchElementException;

@Configuration
public class LeaveRideValidators {

    @Bean
    public IValidator<LeaveRideContext> leaveRideExistsValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.LEAVE_RIDE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(LeaveRideContext ctx) {
                if (ctx.existingRide().isEmpty()) {
                    throw new NoSuchElementException("Ride not found");
                }
            }
        };
    }

    @Bean
    public IValidator<LeaveRideContext> leaveRideHostCannotLeaveValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.LEAVE_RIDE; }
            @Override public int order() { return 20; }
            @Override
            public void validate(LeaveRideContext ctx) {
                RideSummaryDto ride = ctx.existingRide().orElseThrow();
                if (ride.creatorId().equals(ctx.callerRiderId())) {
                    throw new IllegalArgumentException("The ride host cannot leave their own trip");
                }
            }
        };
    }
}

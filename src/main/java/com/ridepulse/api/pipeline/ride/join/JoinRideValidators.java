package com.ridepulse.api.pipeline.ride.join;

import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.NoSuchElementException;

@Configuration
public class JoinRideValidators {

    @Bean
    public IValidator<JoinRideContext> joinRideExistsValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(JoinRideContext ctx) {
                if (ctx.existingRide().isEmpty()) {
                    throw new NoSuchElementException("Ride not found");
                }
            }
        };
    }

    @Bean
    public IValidator<JoinRideContext> joinRideStatusValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return 20; }
            @Override
            public void validate(JoinRideContext ctx) {
                RideSummaryDto ride = ctx.existingRide().orElseThrow();
                if (!"planned".equals(ride.status()) && !"active".equals(ride.status())) {
                    throw new IllegalArgumentException("Only upcoming or ongoing rides can be joined");
                }
            }
        };
    }

    @Bean
    public IValidator<JoinRideContext> joinRideCapacityValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return 30; }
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
        };
    }
}

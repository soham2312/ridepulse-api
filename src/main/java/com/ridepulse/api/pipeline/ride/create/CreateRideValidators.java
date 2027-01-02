package com.ridepulse.api.pipeline.ride.create;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.CreateRideStopRequest;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;
import java.util.NoSuchElementException;

/**
 * Ordered {@link IValidator} implementations for {@link OperationType#CREATE_RIDE},
 * discovered and sorted by {@link com.ridepulse.api.pipeline.core.ValidatorFactory}.
 */
@Configuration
public class CreateRideValidators {

    @Bean
    public IValidator<CreateRideContext> createRideRequiredFieldsValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(CreateRideContext ctx) {
                if (ctx.trimmedTitle().isEmpty()) {
                    throw new IllegalArgumentException("Ride title is required");
                }
                if (ctx.trimmedRouteSummary().isEmpty()) {
                    throw new IllegalArgumentException("Route summary is required (e.g. Bangalore -> Coorg)");
                }
                if (ctx.rawStartTime().isEmpty()) {
                    throw new IllegalArgumentException("Start date/time is required");
                }
            }
        };
    }

    @Bean
    public IValidator<CreateRideContext> createRideStartTimeValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 20; }
            @Override
            public void validate(CreateRideContext ctx) {
                try {
                    Instant.parse(ctx.rawStartTime());
                } catch (Exception ex) {
                    throw new IllegalArgumentException(
                            "startTime must be an ISO-8601 timestamp (e.g. 2027-02-14T05:30:00Z)"
                    );
                }
            }
        };
    }

    @Bean
    public IValidator<CreateRideContext> createRideBoundsValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 30; }
            @Override
            public void validate(CreateRideContext ctx) {
                CreateRideRequest req = ctx.request();
                if (req.maxRiders() != null && req.maxRiders() < 2) {
                    throw new IllegalArgumentException("maxRiders must be at least 2");
                }
                if (req.distanceKm() != null && req.distanceKm() < 1) {
                    throw new IllegalArgumentException("distanceKm must be greater than 0");
                }
            }
        };
    }

    @Bean
    public IValidator<CreateRideContext> createRideStopsValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 40; }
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
        };
    }

    @Bean
    public IValidator<CreateRideContext> createRideHostAndOptionsValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 50; }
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
        };
    }
}

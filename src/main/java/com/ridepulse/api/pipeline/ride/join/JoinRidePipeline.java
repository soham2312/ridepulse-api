package com.ridepulse.api.pipeline.ride.join;

import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.AuthenticateCallerStep;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.IWritePipeline;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.ValidationStep;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.NoSuchElementException;

@Component
public class JoinRidePipeline
        implements IWritePipeline<JoinRideCommand, JoinRideContext, RideDetailResponse> {

    private final AuthenticateCallerStep authenticateCallerStep;
    private final ValidationStep validationStep;
    private final RideRepository rideRepository;

    public JoinRidePipeline(
            AuthenticateCallerStep authenticateCallerStep,
            ValidationStep validationStep,
            RideRepository rideRepository
    ) {
        this.authenticateCallerStep = authenticateCallerStep;
        this.validationStep = validationStep;
        this.rideRepository = rideRepository;
    }

    @Override
    public OperationType operationType() {
        return OperationType.JOIN_RIDE;
    }

    @Override
    public JoinRideContext initContext(JoinRideCommand command) {
        return new JoinRideContext(command);
    }

    @Override
    public List<IPipelineStep<JoinRideContext>> steps() {
        return List.of(
                authenticateCallerStep::execute, // 1. Authenticate caller riderId
                this::fetchData,                 // 2. Fetch existing ride summary
                validationStep::execute,         // 3. Run ordered IValidators via ValidatorFactory
                this::calculateJoinState,        // 4. Determine if participant upsert is needed
                this::upsertParticipant,         // 5. Fine-grained write: public.ride_participants
                this::assembleResult             // 6. Load updated RideDetailResponse
        );
    }

    private void fetchData(JoinRideContext ctx) {
        ctx.setExistingRide(rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId()));
    }

    private void calculateJoinState(JoinRideContext ctx) {
        ctx.setAlreadyJoined(ctx.existingRide().orElseThrow().joinedByMe());
    }

    private void upsertParticipant(JoinRideContext ctx) {
        if (!ctx.isAlreadyJoined()) {
            rideRepository.upsertParticipantJoined(ctx.rideId(), ctx.callerRiderId(), "rider");
        }
    }

    private void assembleResult(JoinRideContext ctx) {
        RideSummaryDto summary = rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId())
                .orElseThrow(() -> new NoSuchElementException("Ride not found"));
        ctx.setResult(new RideDetailResponse(
                summary,
                rideRepository.findRideParticipants(ctx.rideId()),
                rideRepository.findRideStops(ctx.rideId())
        ));
    }
}

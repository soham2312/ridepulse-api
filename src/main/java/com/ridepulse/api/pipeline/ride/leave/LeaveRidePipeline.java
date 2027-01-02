package com.ridepulse.api.pipeline.ride.leave;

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
public class LeaveRidePipeline
        implements IWritePipeline<LeaveRideCommand, LeaveRideContext, RideDetailResponse> {

    private final AuthenticateCallerStep authenticateCallerStep;
    private final ValidationStep validationStep;
    private final RideRepository rideRepository;

    public LeaveRidePipeline(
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
        return OperationType.LEAVE_RIDE;
    }

    @Override
    public LeaveRideContext initContext(LeaveRideCommand command) {
        return new LeaveRideContext(command);
    }

    @Override
    public List<IPipelineStep<LeaveRideContext>> steps() {
        return List.of(
                authenticateCallerStep::execute, // 1. Authenticate caller riderId
                this::fetchData,                 // 2. Fetch existing ride summary
                validationStep::execute,         // 3. Run ordered IValidators via ValidatorFactory
                this::markLeft,                  // 4. Fine-grained write: public.ride_participants
                this::assembleResult             // 5. Load updated RideDetailResponse
        );
    }

    private void fetchData(LeaveRideContext ctx) {
        ctx.setExistingRide(rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId()));
    }

    private void markLeft(LeaveRideContext ctx) {
        rideRepository.markParticipantLeft(ctx.rideId(), ctx.callerRiderId());
    }

    private void assembleResult(LeaveRideContext ctx) {
        RideSummaryDto summary = rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId())
                .orElseThrow(() -> new NoSuchElementException("Ride not found"));
        ctx.setResult(new RideDetailResponse(
                summary,
                rideRepository.findRideParticipants(ctx.rideId()),
                rideRepository.findRideStops(ctx.rideId())
        ));
    }
}

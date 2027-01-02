package com.ridepulse.api.pipeline.ride.leave.step;

import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.leave.LeaveRideContext;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;
import java.util.Set;

@Component
public class AssembleLeaveRideResultStep implements IPipelineStep<LeaveRideContext> {

    private final RideRepository rideRepository;

    public AssembleLeaveRideResultStep(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.LEAVE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(LeaveRideContext ctx) {
        RideSummaryDto summary = rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId())
                .orElseThrow(() -> new NoSuchElementException("Ride not found"));
        ctx.setResult(new RideDetailResponse(
                summary,
                rideRepository.findRideParticipants(ctx.rideId()),
                rideRepository.findRideStops(ctx.rideId())
        ));
    }
}

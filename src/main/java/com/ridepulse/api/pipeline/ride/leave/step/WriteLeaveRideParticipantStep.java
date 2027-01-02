package com.ridepulse.api.pipeline.ride.leave.step;

import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.leave.LeaveRideContext;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteLeaveRideParticipantStep implements IPipelineStep<LeaveRideContext> {

    private final RideRepository rideRepository;

    public WriteLeaveRideParticipantStep(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.LEAVE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(LeaveRideContext ctx) {
        boolean wasJoined = ctx.existingRide().map(RideSummaryDto::joinedByMe).orElse(false);
        int updated = rideRepository.markParticipantLeft(ctx.rideId(), ctx.callerRiderId());
        ctx.setLeftNow(wasJoined && updated > 0);
    }
}

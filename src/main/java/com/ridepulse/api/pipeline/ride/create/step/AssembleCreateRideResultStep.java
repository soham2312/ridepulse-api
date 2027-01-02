package com.ridepulse.api.pipeline.ride.create.step;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideParticipantDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class AssembleCreateRideResultStep implements IPipelineStep<CreateRideContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.CREATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(CreateRideContext ctx) {
        RiderSummaryDto host = ctx.hostRider().orElseThrow();
        CreateRideRequest req = ctx.request();

        RideSummaryDto summary = new RideSummaryDto(
                ctx.createdRideId(),
                ctx.callerRiderId(),
                host.username(),
                host.avatarUrl(),
                ctx.trimmedTitle(),
                ctx.trimmedDescription(),
                ctx.trimmedRouteSummary(),
                ctx.normalizedRideStyle(),
                req.distanceKm(),
                req.maxRiders(),
                1,
                ctx.insertedStops().size(),
                true,
                "planned",
                ctx.parsedStartTime().toString(),
                ctx.activeOptionCodes()
        );

        RideParticipantDto hostParticipant = new RideParticipantDto(
                ctx.callerRiderId(),
                host.username(),
                host.displayName(),
                host.avatarUrl(),
                host.bikeModel(),
                "host",
                ctx.hostJoinedAt()
        );

        ctx.setResult(new RideDetailResponse(
                summary,
                List.of(hostParticipant),
                ctx.insertedStops(),
                ctx.trimmedHostPhone(),
                null
        ));
    }
}

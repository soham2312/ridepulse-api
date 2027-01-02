package com.ridepulse.api.pipeline.ride;

import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

import java.util.Optional;

public final class JoinRideContext extends BasePipelineContext<RideDetailResponse> {

    private final Long rideId;

    // Populated in FETCH_DATA (200)
    private Optional<RideSummaryDto> existingRide = Optional.empty();

    // Populated in PROCESS_AND_CALCULATE (400)
    private boolean alreadyJoined;

    public JoinRideContext(Long callerRiderId, Long rideId) {
        super(OperationType.JOIN_RIDE, callerRiderId);
        this.rideId = rideId;
    }

    public Long rideId() { return rideId; }

    public Optional<RideSummaryDto> existingRide() { return existingRide; }
    public void setExistingRide(Optional<RideSummaryDto> existingRide) { this.existingRide = existingRide; }

    public boolean isAlreadyJoined() { return alreadyJoined; }
    public void setAlreadyJoined(boolean alreadyJoined) { this.alreadyJoined = alreadyJoined; }
}

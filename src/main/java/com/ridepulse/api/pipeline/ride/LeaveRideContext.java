package com.ridepulse.api.pipeline.ride;

import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

import java.util.Optional;

public final class LeaveRideContext extends BasePipelineContext<RideDetailResponse> {

    private final Long rideId;

    // Populated in FETCH_DATA (200)
    private Optional<RideSummaryDto> existingRide = Optional.empty();

    public LeaveRideContext(Long callerRiderId, Long rideId) {
        super(OperationType.LEAVE_RIDE, callerRiderId);
        this.rideId = rideId;
    }

    public Long rideId() { return rideId; }

    public Optional<RideSummaryDto> existingRide() { return existingRide; }
    public void setExistingRide(Optional<RideSummaryDto> existingRide) { this.existingRide = existingRide; }
}

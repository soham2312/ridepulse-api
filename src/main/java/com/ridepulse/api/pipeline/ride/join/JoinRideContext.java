package com.ridepulse.api.pipeline.ride.join;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

import java.util.Optional;

public final class JoinRideContext extends BasePipelineContext<RideDetailResponse> {

    private final Long rideId;
    private Optional<RideSummaryDto> existingRide = Optional.empty();
    private Optional<RiderSummaryDto> callerRider = Optional.empty();
    private boolean alreadyJoined;
    private NotificationDto createdHostJoinAlert;

    public JoinRideContext(JoinRideCommand command) {
        super(OperationType.JOIN_RIDE, command.authHeader());
        this.rideId = command.rideId();
    }

    public Long rideId() { return rideId; }

    public Optional<RideSummaryDto> existingRide() { return existingRide; }
    public void setExistingRide(Optional<RideSummaryDto> existingRide) { this.existingRide = existingRide; }

    public Optional<RiderSummaryDto> callerRider() { return callerRider; }
    public void setCallerRider(Optional<RiderSummaryDto> callerRider) { this.callerRider = callerRider; }

    public boolean isAlreadyJoined() { return alreadyJoined; }
    public void setAlreadyJoined(boolean alreadyJoined) { this.alreadyJoined = alreadyJoined; }

    public NotificationDto createdHostJoinAlert() { return createdHostJoinAlert; }
    public void setCreatedHostJoinAlert(NotificationDto createdHostJoinAlert) {
        this.createdHostJoinAlert = createdHostJoinAlert;
    }
}

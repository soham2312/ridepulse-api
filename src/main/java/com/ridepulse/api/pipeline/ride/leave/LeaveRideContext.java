package com.ridepulse.api.pipeline.ride.leave;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

import java.util.Optional;

public final class LeaveRideContext extends BasePipelineContext<RideDetailResponse> {

    private final Long rideId;
    private Optional<RideSummaryDto> existingRide = Optional.empty();
    private Optional<RiderSummaryDto> callerRider = Optional.empty();
    private boolean leftNow;
    private NotificationDto createdHostLeaveAlert;

    public LeaveRideContext(LeaveRideCommand command) {
        super(OperationType.LEAVE_RIDE, command.authHeader());
        this.rideId = command.rideId();
    }

    public Long rideId() { return rideId; }

    public Optional<RideSummaryDto> existingRide() { return existingRide; }
    public void setExistingRide(Optional<RideSummaryDto> existingRide) { this.existingRide = existingRide; }

    public Optional<RiderSummaryDto> callerRider() { return callerRider; }
    public void setCallerRider(Optional<RiderSummaryDto> callerRider) { this.callerRider = callerRider; }

    public boolean isLeftNow() { return leftNow; }
    public void setLeftNow(boolean leftNow) { this.leftNow = leftNow; }

    public NotificationDto createdHostLeaveAlert() { return createdHostLeaveAlert; }
    public void setCreatedHostLeaveAlert(NotificationDto createdHostLeaveAlert) {
        this.createdHostLeaveAlert = createdHostLeaveAlert;
    }
}

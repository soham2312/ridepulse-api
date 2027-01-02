package com.ridepulse.api.pipeline.ride.start;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;

import java.util.List;
import java.util.Optional;

public final class StartRideContext extends BasePipelineContext<RideDetailResponse> {

    private final Long rideId;
    private Optional<ExistingRideRow> existingRide = Optional.empty();
    private List<NotificationDto> createdNotifications = List.of();

    public StartRideContext(StartRideCommand command) {
        super(OperationType.START_RIDE, command.authHeader());
        this.rideId = command.rideId();
    }

    public Long rideId() { return rideId; }

    public Optional<ExistingRideRow> existingRide() { return existingRide; }
    public void setExistingRide(Optional<ExistingRideRow> existingRide) { this.existingRide = existingRide; }

    public List<NotificationDto> createdNotifications() { return createdNotifications; }
    public void setCreatedNotifications(List<NotificationDto> createdNotifications) {
        this.createdNotifications = createdNotifications;
    }
}

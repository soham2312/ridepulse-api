package com.ridepulse.api.pipeline.ride.complete;

import com.ridepulse.api.dto.ApiDtos.CompleteRideRequest;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;

import java.util.List;
import java.util.Optional;

public final class CompleteRideContext extends BasePipelineContext<RideDetailResponse> {

    private final Long rideId;
    private final Integer actualDistanceKm;
    private final String completionNote;
    private Optional<ExistingRideRow> existingRide = Optional.empty();
    private List<NotificationDto> createdNotifications = List.of();

    public CompleteRideContext(CompleteRideCommand command) {
        super(OperationType.COMPLETE_RIDE, command.authHeader());
        this.rideId = command.rideId();
        CompleteRideRequest req = command.request();
        this.actualDistanceKm = req != null ? req.actualDistanceKm() : null;
        this.completionNote = (req != null && req.completionNote() != null && !req.completionNote().isBlank())
                ? req.completionNote().trim()
                : null;
    }

    public Long rideId() { return rideId; }
    public Integer actualDistanceKm() { return actualDistanceKm; }
    public String completionNote() { return completionNote; }

    public Optional<ExistingRideRow> existingRide() { return existingRide; }
    public void setExistingRide(Optional<ExistingRideRow> existingRide) { this.existingRide = existingRide; }

    public List<NotificationDto> createdNotifications() { return createdNotifications; }
    public void setCreatedNotifications(List<NotificationDto> createdNotifications) {
        this.createdNotifications = createdNotifications;
    }
}

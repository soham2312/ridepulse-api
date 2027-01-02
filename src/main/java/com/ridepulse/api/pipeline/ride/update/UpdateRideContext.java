package com.ridepulse.api.pipeline.ride.update;

import com.ridepulse.api.dto.ApiDtos.FieldChangeDto;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideStopDto;
import com.ridepulse.api.dto.ApiDtos.UpdateRideRequest;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import com.ridepulse.api.repository.RideRepository.PreparedStopRow;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public final class UpdateRideContext extends BasePipelineContext<RideDetailResponse> {

    private final Long rideId;
    private final UpdateRideRequest request;

    // Built in BuildUpdateRideContextStep
    private String trimmedHostNote;
    private List<Long> uniqueOptionIds;

    // Read in ReadUpdateRideDataStep
    private Optional<ExistingRideRow> existingRide = Optional.empty();
    private List<RideStopDto> existingStops = List.of();
    private List<String> activeOptionCodes = List.of();

    // Calculated in CalculateUpdateRideStep
    private String targetTitle;
    private String targetDescription;
    private String targetRouteSummary;
    private String targetRideStyle;
    private Integer targetDistanceKm;
    private Integer targetMaxRiders;
    private Instant targetStartTime;
    private double targetStartLat;
    private double targetStartLng;
    private double targetEndLat;
    private double targetEndLng;
    private String targetStatus;
    private String targetHostPhone;
    private List<PreparedStopRow> preparedStops;
    private List<FieldChangeDto> fieldChanges = List.of();
    private boolean shouldFanOutNotifications;
    private String notificationChangeType;
    private String notificationInitialAgreementStatus;
    private String notificationTitle;
    private String notificationMessage;

    // Populated by fine-grained write steps
    private Long createdChangeEventId;
    private List<NotificationDto> fannedOutNotifications = List.of();

    public UpdateRideContext(UpdateRideCommand command) {
        super(OperationType.UPDATE_RIDE, command.authHeader());
        this.rideId = command.rideId();
        this.request = command.request();
    }

    public Long rideId() { return rideId; }
    public UpdateRideRequest request() { return request; }

    public String trimmedHostNote() { return trimmedHostNote; }
    public void setTrimmedHostNote(String trimmedHostNote) { this.trimmedHostNote = trimmedHostNote; }

    public List<Long> uniqueOptionIds() { return uniqueOptionIds; }
    public void setUniqueOptionIds(List<Long> uniqueOptionIds) { this.uniqueOptionIds = uniqueOptionIds; }

    public Optional<ExistingRideRow> existingRide() { return existingRide; }
    public void setExistingRide(Optional<ExistingRideRow> existingRide) { this.existingRide = existingRide; }

    public List<RideStopDto> existingStops() { return existingStops; }
    public void setExistingStops(List<RideStopDto> existingStops) { this.existingStops = existingStops; }

    public List<String> activeOptionCodes() { return activeOptionCodes; }
    public void setActiveOptionCodes(List<String> activeOptionCodes) { this.activeOptionCodes = activeOptionCodes; }

    public String targetTitle() { return targetTitle; }
    public void setTargetTitle(String targetTitle) { this.targetTitle = targetTitle; }

    public String targetDescription() { return targetDescription; }
    public void setTargetDescription(String targetDescription) { this.targetDescription = targetDescription; }

    public String targetRouteSummary() { return targetRouteSummary; }
    public void setTargetRouteSummary(String targetRouteSummary) { this.targetRouteSummary = targetRouteSummary; }

    public String targetRideStyle() { return targetRideStyle; }
    public void setTargetRideStyle(String targetRideStyle) { this.targetRideStyle = targetRideStyle; }

    public Integer targetDistanceKm() { return targetDistanceKm; }
    public void setTargetDistanceKm(Integer targetDistanceKm) { this.targetDistanceKm = targetDistanceKm; }

    public Integer targetMaxRiders() { return targetMaxRiders; }
    public void setTargetMaxRiders(Integer targetMaxRiders) { this.targetMaxRiders = targetMaxRiders; }

    public Instant targetStartTime() { return targetStartTime; }
    public void setTargetStartTime(Instant targetStartTime) { this.targetStartTime = targetStartTime; }

    public double targetStartLat() { return targetStartLat; }
    public void setTargetStartLat(double targetStartLat) { this.targetStartLat = targetStartLat; }

    public double targetStartLng() { return targetStartLng; }
    public void setTargetStartLng(double targetStartLng) { this.targetStartLng = targetStartLng; }

    public double targetEndLat() { return targetEndLat; }
    public void setTargetEndLat(double targetEndLat) { this.targetEndLat = targetEndLat; }

    public double targetEndLng() { return targetEndLng; }
    public void setTargetEndLng(double targetEndLng) { this.targetEndLng = targetEndLng; }

    public String targetStatus() { return targetStatus; }
    public void setTargetStatus(String targetStatus) { this.targetStatus = targetStatus; }

    public String targetHostPhone() { return targetHostPhone; }
    public void setTargetHostPhone(String targetHostPhone) { this.targetHostPhone = targetHostPhone; }

    public List<PreparedStopRow> preparedStops() { return preparedStops; }
    public void setPreparedStops(List<PreparedStopRow> preparedStops) { this.preparedStops = preparedStops; }

    public List<FieldChangeDto> fieldChanges() { return fieldChanges; }
    public void setFieldChanges(List<FieldChangeDto> fieldChanges) { this.fieldChanges = fieldChanges; }

    public boolean shouldFanOutNotifications() { return shouldFanOutNotifications; }
    public void setShouldFanOutNotifications(boolean shouldFanOutNotifications) {
        this.shouldFanOutNotifications = shouldFanOutNotifications;
    }

    public String notificationChangeType() { return notificationChangeType; }
    public void setNotificationChangeType(String notificationChangeType) {
        this.notificationChangeType = notificationChangeType;
    }

    public String notificationInitialAgreementStatus() { return notificationInitialAgreementStatus; }
    public void setNotificationInitialAgreementStatus(String notificationInitialAgreementStatus) {
        this.notificationInitialAgreementStatus = notificationInitialAgreementStatus;
    }

    public String notificationTitle() { return notificationTitle; }
    public void setNotificationTitle(String notificationTitle) { this.notificationTitle = notificationTitle; }

    public String notificationMessage() { return notificationMessage; }
    public void setNotificationMessage(String notificationMessage) { this.notificationMessage = notificationMessage; }

    public Long createdChangeEventId() { return createdChangeEventId; }
    public void setCreatedChangeEventId(Long createdChangeEventId) {
        this.createdChangeEventId = createdChangeEventId;
    }

    public List<NotificationDto> fannedOutNotifications() { return fannedOutNotifications; }
    public void setFannedOutNotifications(List<NotificationDto> fannedOutNotifications) {
        this.fannedOutNotifications = fannedOutNotifications;
    }
}

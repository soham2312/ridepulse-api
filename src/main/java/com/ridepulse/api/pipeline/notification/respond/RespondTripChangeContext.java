package com.ridepulse.api.pipeline.notification.respond;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RespondNotificationRequest;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.repository.NotificationRepository.NotificationLookupRow;

import java.util.Optional;

public final class RespondTripChangeContext extends BasePipelineContext<NotificationDto> {

    private final Long notificationId;
    private final RespondNotificationRequest request;

    // Built in BuildRespondTripChangeContextStep
    private String normalizedAction;
    private String trimmedCallbackPhone;
    private String trimmedCallbackNote;

    // Read in ReadRespondTripChangeDataStep
    private Optional<NotificationLookupRow> targetNotification = Optional.empty();
    private Optional<RiderSummaryDto> callerRider = Optional.empty();

    // Calculated in CalculateRespondTripChangeStep
    private String targetAgreementStatus;
    private boolean shouldNotifyHostCallback;
    private String hostCallbackTitle;
    private String hostCallbackMessage;

    // Populated in WriteHostCallbackAlertStep
    private NotificationDto createdHostCallbackAlert;

    public RespondTripChangeContext(RespondTripChangeCommand command) {
        super(OperationType.RESPOND_TRIP_CHANGE, command.authHeader());
        this.notificationId = command.notificationId();
        this.request = command.request();
    }

    public Long notificationId() { return notificationId; }
    public RespondNotificationRequest request() { return request; }

    public String normalizedAction() { return normalizedAction; }
    public void setNormalizedAction(String normalizedAction) { this.normalizedAction = normalizedAction; }

    public String trimmedCallbackPhone() { return trimmedCallbackPhone; }
    public void setTrimmedCallbackPhone(String trimmedCallbackPhone) { this.trimmedCallbackPhone = trimmedCallbackPhone; }

    public String trimmedCallbackNote() { return trimmedCallbackNote; }
    public void setTrimmedCallbackNote(String trimmedCallbackNote) { this.trimmedCallbackNote = trimmedCallbackNote; }

    public Optional<NotificationLookupRow> targetNotification() { return targetNotification; }
    public void setTargetNotification(Optional<NotificationLookupRow> targetNotification) {
        this.targetNotification = targetNotification;
    }

    public Optional<RiderSummaryDto> callerRider() { return callerRider; }
    public void setCallerRider(Optional<RiderSummaryDto> callerRider) { this.callerRider = callerRider; }

    public String targetAgreementStatus() { return targetAgreementStatus; }
    public void setTargetAgreementStatus(String targetAgreementStatus) {
        this.targetAgreementStatus = targetAgreementStatus;
    }

    public boolean shouldNotifyHostCallback() { return shouldNotifyHostCallback; }
    public void setShouldNotifyHostCallback(boolean shouldNotifyHostCallback) {
        this.shouldNotifyHostCallback = shouldNotifyHostCallback;
    }

    public String hostCallbackTitle() { return hostCallbackTitle; }
    public void setHostCallbackTitle(String hostCallbackTitle) { this.hostCallbackTitle = hostCallbackTitle; }

    public String hostCallbackMessage() { return hostCallbackMessage; }
    public void setHostCallbackMessage(String hostCallbackMessage) { this.hostCallbackMessage = hostCallbackMessage; }

    public NotificationDto createdHostCallbackAlert() { return createdHostCallbackAlert; }
    public void setCreatedHostCallbackAlert(NotificationDto createdHostCallbackAlert) {
        this.createdHostCallbackAlert = createdHostCallbackAlert;
    }
}

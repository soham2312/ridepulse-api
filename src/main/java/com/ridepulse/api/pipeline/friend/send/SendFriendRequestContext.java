package com.ridepulse.api.pipeline.friend.send;

import com.ridepulse.api.dto.ApiDtos.FriendshipStatusResponse;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.repository.FriendRepository.FriendshipRow;

import java.util.Optional;

public final class SendFriendRequestContext extends BasePipelineContext<FriendshipStatusResponse> {

    private final Long targetRiderId;
    private Optional<RiderSummaryDto> callerRider = Optional.empty();
    private Optional<RiderSummaryDto> targetRider = Optional.empty();
    private Optional<FriendshipRow> existingPair = Optional.empty();
    private boolean autoAccepted;
    private NotificationDto createdNotification;

    public SendFriendRequestContext(SendFriendRequestCommand command) {
        super(OperationType.SEND_FRIEND_REQUEST, command.authHeader());
        this.targetRiderId = command.targetRiderId();
    }

    public Long targetRiderId() { return targetRiderId; }

    public Optional<RiderSummaryDto> callerRider() { return callerRider; }
    public void setCallerRider(Optional<RiderSummaryDto> callerRider) { this.callerRider = callerRider; }

    public Optional<RiderSummaryDto> targetRider() { return targetRider; }
    public void setTargetRider(Optional<RiderSummaryDto> targetRider) { this.targetRider = targetRider; }

    public Optional<FriendshipRow> existingPair() { return existingPair; }
    public void setExistingPair(Optional<FriendshipRow> existingPair) { this.existingPair = existingPair; }

    public boolean isAutoAccepted() { return autoAccepted; }
    public void setAutoAccepted(boolean autoAccepted) { this.autoAccepted = autoAccepted; }

    public NotificationDto createdNotification() { return createdNotification; }
    public void setCreatedNotification(NotificationDto createdNotification) {
        this.createdNotification = createdNotification;
    }
}

package com.ridepulse.api.pipeline.friend.respond;

import com.ridepulse.api.dto.ApiDtos.FriendshipStatusResponse;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.repository.FriendRepository.FriendshipRow;

import java.util.Locale;
import java.util.Optional;

public final class RespondFriendRequestContext extends BasePipelineContext<FriendshipStatusResponse> {

    private final Long targetRiderId;
    private final String normalizedAction;
    private Optional<RiderSummaryDto> callerRider = Optional.empty();
    private Optional<RiderSummaryDto> targetRider = Optional.empty();
    private Optional<FriendshipRow> existingPair = Optional.empty();
    private NotificationDto createdAcceptedNotification;

    public RespondFriendRequestContext(RespondFriendRequestCommand command) {
        super(OperationType.RESPOND_FRIEND_REQUEST, command.authHeader());
        this.targetRiderId = command.targetRiderId();
        this.normalizedAction = command.action() == null
                ? ""
                : command.action().trim().toUpperCase(Locale.ROOT);
    }

    public Long targetRiderId() { return targetRiderId; }
    public String normalizedAction() { return normalizedAction; }
    public boolean isAccept() { return "ACCEPT".equals(normalizedAction); }

    public Optional<RiderSummaryDto> callerRider() { return callerRider; }
    public void setCallerRider(Optional<RiderSummaryDto> callerRider) { this.callerRider = callerRider; }

    public Optional<RiderSummaryDto> targetRider() { return targetRider; }
    public void setTargetRider(Optional<RiderSummaryDto> targetRider) { this.targetRider = targetRider; }

    public Optional<FriendshipRow> existingPair() { return existingPair; }
    public void setExistingPair(Optional<FriendshipRow> existingPair) { this.existingPair = existingPair; }

    public NotificationDto createdAcceptedNotification() { return createdAcceptedNotification; }
    public void setCreatedAcceptedNotification(NotificationDto createdAcceptedNotification) {
        this.createdAcceptedNotification = createdAcceptedNotification;
    }
}

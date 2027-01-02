package com.ridepulse.api.pipeline.friend.remove;

import com.ridepulse.api.dto.ApiDtos.FriendshipStatusResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.repository.FriendRepository.FriendshipRow;

import java.util.Optional;

public final class RemoveFriendContext extends BasePipelineContext<FriendshipStatusResponse> {

    private final Long targetRiderId;
    private final boolean block;
    private Optional<RiderSummaryDto> targetRider = Optional.empty();
    private Optional<FriendshipRow> existingPair = Optional.empty();

    public RemoveFriendContext(RemoveFriendCommand command) {
        super(OperationType.REMOVE_FRIEND, command.authHeader());
        this.targetRiderId = command.targetRiderId();
        this.block = command.block();
    }

    public Long targetRiderId() { return targetRiderId; }
    public boolean isBlock() { return block; }

    public Optional<RiderSummaryDto> targetRider() { return targetRider; }
    public void setTargetRider(Optional<RiderSummaryDto> targetRider) { this.targetRider = targetRider; }

    public Optional<FriendshipRow> existingPair() { return existingPair; }
    public void setExistingPair(Optional<FriendshipRow> existingPair) { this.existingPair = existingPair; }
}

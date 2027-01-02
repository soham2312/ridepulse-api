package com.ridepulse.api.pipeline.ride.invite;

import com.ridepulse.api.dto.ApiDtos.InviteFriendsRequest;
import com.ridepulse.api.dto.ApiDtos.InviteFriendsResponse;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class InviteFriendsContext extends BasePipelineContext<InviteFriendsResponse> {

    private final Long rideId;
    private final List<Long> requestedFriendIds;
    private Optional<RiderSummaryDto> callerRider = Optional.empty();
    private Optional<RideSummaryDto> existingRide = Optional.empty();
    private Set<Long> acceptedFriendIds = Set.of();
    private Set<Long> alreadyJoinedRiderIds = Set.of();
    private final List<NotificationDto> createdInvites = new ArrayList<>();

    public InviteFriendsContext(InviteFriendsCommand command) {
        super(OperationType.INVITE_FRIENDS_TO_RIDE, command.authHeader());
        this.rideId = command.rideId();
        InviteFriendsRequest req = command.request();
        if (req == null || req.friendRiderIds() == null) {
            this.requestedFriendIds = List.of();
        } else {
            this.requestedFriendIds = new ArrayList<>(
                    new LinkedHashSet<>(req.friendRiderIds().stream().filter(Objects::nonNull).toList())
            );
        }
    }

    public Long rideId() { return rideId; }
    public List<Long> requestedFriendIds() { return requestedFriendIds; }

    public Optional<RiderSummaryDto> callerRider() { return callerRider; }
    public void setCallerRider(Optional<RiderSummaryDto> callerRider) { this.callerRider = callerRider; }

    public Optional<RideSummaryDto> existingRide() { return existingRide; }
    public void setExistingRide(Optional<RideSummaryDto> existingRide) { this.existingRide = existingRide; }

    public Set<Long> acceptedFriendIds() { return acceptedFriendIds; }
    public void setAcceptedFriendIds(Set<Long> acceptedFriendIds) { this.acceptedFriendIds = acceptedFriendIds; }

    public Set<Long> alreadyJoinedRiderIds() { return alreadyJoinedRiderIds; }
    public void setAlreadyJoinedRiderIds(Set<Long> alreadyJoinedRiderIds) {
        this.alreadyJoinedRiderIds = alreadyJoinedRiderIds;
    }

    public List<NotificationDto> createdInvites() { return createdInvites; }
}

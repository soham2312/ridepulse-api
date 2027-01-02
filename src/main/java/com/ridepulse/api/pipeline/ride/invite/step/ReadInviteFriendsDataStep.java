package com.ridepulse.api.pipeline.ride.invite.step;

import com.ridepulse.api.dto.ApiDtos.RideParticipantDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.invite.InviteFriendsContext;
import com.ridepulse.api.repository.FriendRepository;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ReadInviteFriendsDataStep implements IPipelineStep<InviteFriendsContext> {

    private final RiderRepository riderRepository;
    private final RideRepository rideRepository;
    private final FriendRepository friendRepository;

    public ReadInviteFriendsDataStep(
            RiderRepository riderRepository,
            RideRepository rideRepository,
            FriendRepository friendRepository
    ) {
        this.riderRepository = riderRepository;
        this.rideRepository = rideRepository;
        this.friendRepository = friendRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.INVITE_FRIENDS_TO_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(InviteFriendsContext ctx) {
        ctx.setCallerRider(riderRepository.findById(ctx.callerRiderId()));
        if (ctx.rideId() != null) {
            ctx.setExistingRide(rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId()));
            ctx.setAlreadyJoinedRiderIds(
                    rideRepository.findRideParticipants(ctx.rideId()).stream()
                            .map(RideParticipantDto::riderId)
                            .collect(Collectors.toSet())
            );
        }
        ctx.setAcceptedFriendIds(
                friendRepository.findAcceptedFriendIdsAmong(ctx.callerRiderId(), ctx.requestedFriendIds())
        );
    }
}

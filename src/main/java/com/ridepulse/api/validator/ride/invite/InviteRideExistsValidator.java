package com.ridepulse.api.validator.ride.invite;

import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.ride.invite.InviteFriendsContext;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
public class InviteRideExistsValidator implements IValidator<InviteFriendsContext> {

    @Override
    public OperationType operationType() {
        return OperationType.INVITE_FRIENDS_TO_RIDE;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void validate(InviteFriendsContext ctx) {
        if (ctx.existingRide().isEmpty()) {
            throw new NoSuchElementException("Ride not found");
        }
        RideSummaryDto ride = ctx.existingRide().get();
        if ("completed".equals(ride.status()) || "cancelled".equals(ride.status())) {
            throw new IllegalArgumentException("Cannot invite friends to a completed or cancelled trip");
        }
    }
}

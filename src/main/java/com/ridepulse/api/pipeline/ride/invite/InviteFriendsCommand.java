package com.ridepulse.api.pipeline.ride.invite;

import com.ridepulse.api.dto.ApiDtos.InviteFriendsRequest;

public record InviteFriendsCommand(
        String authHeader,
        Long rideId,
        InviteFriendsRequest request
) {}

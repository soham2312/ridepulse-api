package com.ridepulse.api.pipeline.ride.complete;

import com.ridepulse.api.dto.ApiDtos.CompleteRideRequest;

public record CompleteRideCommand(
        String authHeader,
        Long rideId,
        CompleteRideRequest request
) {}

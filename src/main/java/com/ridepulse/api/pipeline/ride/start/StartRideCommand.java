package com.ridepulse.api.pipeline.ride.start;

public record StartRideCommand(
        String authHeader,
        Long rideId
) {}

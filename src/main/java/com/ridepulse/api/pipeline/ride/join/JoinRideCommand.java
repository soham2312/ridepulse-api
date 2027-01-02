package com.ridepulse.api.pipeline.ride.join;

public record JoinRideCommand(String authHeader, Long rideId) {}

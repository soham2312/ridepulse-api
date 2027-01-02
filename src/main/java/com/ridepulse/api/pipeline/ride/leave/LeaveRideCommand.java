package com.ridepulse.api.pipeline.ride.leave;

public record LeaveRideCommand(String authHeader, Long rideId) {}

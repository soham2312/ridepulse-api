package com.ridepulse.api.pipeline.ride.update;

import com.ridepulse.api.dto.ApiDtos.UpdateRideRequest;

public record UpdateRideCommand(String authHeader, Long rideId, UpdateRideRequest request) {}

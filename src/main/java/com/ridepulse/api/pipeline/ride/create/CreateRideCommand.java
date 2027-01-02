package com.ridepulse.api.pipeline.ride.create;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;

public record CreateRideCommand(String authHeader, CreateRideRequest request) {}

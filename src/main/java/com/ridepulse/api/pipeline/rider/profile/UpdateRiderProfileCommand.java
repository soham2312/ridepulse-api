package com.ridepulse.api.pipeline.rider.profile;

import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;

public record UpdateRiderProfileCommand(String authHeader, UpdateRiderRequest request) {}

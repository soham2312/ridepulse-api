package com.ridepulse.api.pipeline.rider.prefs;

import com.ridepulse.api.dto.ApiDtos.UpdatePreferencesRequest;

public record UpdateRiderPreferencesCommand(String authHeader, UpdatePreferencesRequest request) {}

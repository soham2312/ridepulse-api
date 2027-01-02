package com.ridepulse.api.pipeline.preference.add;

import com.ridepulse.api.dto.ApiDtos.CreateOptionRequest;

public record AddPreferenceOptionCommand(
        String authHeader,
        String categoryCode,
        CreateOptionRequest request
) {}

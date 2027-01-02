package com.ridepulse.api.pipeline.notification.respond;

import com.ridepulse.api.dto.ApiDtos.RespondNotificationRequest;

public record RespondTripChangeCommand(
        String authHeader,
        Long notificationId,
        RespondNotificationRequest request
) {}

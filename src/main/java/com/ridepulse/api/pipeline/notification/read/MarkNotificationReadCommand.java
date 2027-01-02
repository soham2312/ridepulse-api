package com.ridepulse.api.pipeline.notification.read;

public record MarkNotificationReadCommand(String authHeader, Long notificationId) {}

package com.ridepulse.api.pipeline.notification.read;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.repository.NotificationRepository.NotificationLookupRow;

import java.util.Optional;

public final class MarkNotificationReadContext extends BasePipelineContext<NotificationDto> {

    private final Long notificationId;
    private Optional<NotificationLookupRow> targetNotification = Optional.empty();

    public MarkNotificationReadContext(MarkNotificationReadCommand command) {
        super(OperationType.MARK_NOTIFICATION_READ, command.authHeader());
        this.notificationId = command.notificationId();
    }

    public Long notificationId() { return notificationId; }

    public Optional<NotificationLookupRow> targetNotification() { return targetNotification; }
    public void setTargetNotification(Optional<NotificationLookupRow> targetNotification) {
        this.targetNotification = targetNotification;
    }
}

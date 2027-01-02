package com.ridepulse.api.pipeline.notification.readall;

import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

public final class MarkAllNotificationsReadContext extends BasePipelineContext<Integer> {

    private int updatedCount;

    public MarkAllNotificationsReadContext(MarkAllNotificationsReadCommand command) {
        super(OperationType.MARK_ALL_NOTIFICATIONS_READ, command.authHeader());
    }

    public int updatedCount() { return updatedCount; }
    public void setUpdatedCount(int updatedCount) { this.updatedCount = updatedCount; }
}

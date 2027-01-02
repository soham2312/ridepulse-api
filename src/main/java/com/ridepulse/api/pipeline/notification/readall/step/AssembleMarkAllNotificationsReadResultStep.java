package com.ridepulse.api.pipeline.notification.readall.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.notification.readall.MarkAllNotificationsReadContext;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class AssembleMarkAllNotificationsReadResultStep
        implements IPipelineStep<MarkAllNotificationsReadContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.MARK_ALL_NOTIFICATIONS_READ);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(MarkAllNotificationsReadContext ctx) {
        ctx.setResult(ctx.updatedCount());
    }
}

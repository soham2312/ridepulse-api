package com.ridepulse.api.event;

import com.ridepulse.api.pipeline.core.OperationType;

public record PipelineCommittedEvent(
        OperationType operationType,
        Long actorRiderId,
        Object command,
        Object result
) {}

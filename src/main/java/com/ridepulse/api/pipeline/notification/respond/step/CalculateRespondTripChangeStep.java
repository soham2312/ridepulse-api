package com.ridepulse.api.pipeline.notification.respond.step;

import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import com.ridepulse.api.repository.NotificationRepository.NotificationLookupRow;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class CalculateRespondTripChangeStep implements IPipelineStep<RespondTripChangeContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.RESPOND_TRIP_CHANGE);
    }

    @Override
    public int order() {
        return PipelineOrder.PROCESS;
    }

    @Override
    public void execute(RespondTripChangeContext ctx) {
        NotificationLookupRow notif = ctx.targetNotification().orElseThrow();
        RiderSummaryDto rider = ctx.callerRider().orElseThrow();

        if ("AGREE".equals(ctx.normalizedAction())) {
            ctx.setTargetAgreementStatus("AGREED");
            ctx.setShouldNotifyHostCallback(false);
            return;
        }

        ctx.setTargetAgreementStatus("CALLBACK_REQUESTED");
        ctx.setShouldNotifyHostCallback(true);
        ctx.setHostCallbackTitle("Callback Requested: " + notif.rideTitle());

        StringBuilder msg = new StringBuilder()
                .append("@")
                .append(rider.username())
                .append(" did not agree to the latest trip changes and requested a callback.");
        if (ctx.trimmedCallbackPhone() != null) {
            msg.append(" Phone: ").append(ctx.trimmedCallbackPhone()).append(".");
        }
        if (ctx.trimmedCallbackNote() != null) {
            msg.append(" Note: \"").append(ctx.trimmedCallbackNote()).append("\"");
        }
        ctx.setHostCallbackMessage(msg.toString());
    }
}

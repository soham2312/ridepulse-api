package com.ridepulse.api.pipeline.notification.respond.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.NotificationRepository.NotificationLookupRow;
import com.ridepulse.api.service.NotificationSseHub;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.NoSuchElementException;
import java.util.Set;

@Component
public class AssembleRespondTripChangeResultStep implements IPipelineStep<RespondTripChangeContext> {

    private final NotificationRepository notificationRepository;
    private final NotificationSseHub notificationSseHub;

    public AssembleRespondTripChangeResultStep(
            NotificationRepository notificationRepository,
            NotificationSseHub notificationSseHub
    ) {
        this.notificationRepository = notificationRepository;
        this.notificationSseHub = notificationSseHub;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.RESPOND_TRIP_CHANGE);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(RespondTripChangeContext ctx) {
        NotificationLookupRow notif = ctx.targetNotification().orElseThrow();
        NotificationDto hostAlert = ctx.createdHostCallbackAlert();

        Runnable dispatchSse = () -> {
            if (hostAlert != null) {
                notificationSseHub.pushNotification(notif.rideCreatorId(), hostAlert);
            }
            notificationSseHub.pushRideTallyRefresh(
                    notif.rideCreatorId(),
                    notif.rideId(),
                    notif.changeEventId()
            );
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            dispatchSse.run();
                        }
                    }
            );
        } else {
            dispatchSse.run();
        }

        NotificationDto updated = notificationRepository
                .findNotificationDtoById(ctx.notificationId(), ctx.callerRiderId())
                .orElseThrow(() -> new NoSuchElementException("Notification not found"));
        ctx.setResult(updated);
    }
}

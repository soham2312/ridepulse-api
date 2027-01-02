package com.ridepulse.api.pipeline.ride.leave.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.leave.LeaveRideContext;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.service.NotificationSseHub;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.NoSuchElementException;
import java.util.Set;

@Component
public class AssembleLeaveRideResultStep implements IPipelineStep<LeaveRideContext> {

    private final RideRepository rideRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationSseHub notificationSseHub;

    public AssembleLeaveRideResultStep(
            RideRepository rideRepository,
            NotificationRepository notificationRepository,
            NotificationSseHub notificationSseHub
    ) {
        this.rideRepository = rideRepository;
        this.notificationRepository = notificationRepository;
        this.notificationSseHub = notificationSseHub;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.LEAVE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(LeaveRideContext ctx) {
        RideSummaryDto summary = rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId())
                .orElseThrow(() -> new NoSuchElementException("Ride not found"));

        NotificationDto hostAlert = ctx.createdHostLeaveAlert();
        if (hostAlert != null) {
            Runnable push = () -> notificationSseHub.pushNotification(summary.creatorId(), hostAlert);
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        push.run();
                    }
                });
            } else {
                push.run();
            }
        }

        ctx.setResult(new RideDetailResponse(
                summary,
                rideRepository.findRideParticipants(ctx.rideId()),
                rideRepository.findRideStops(ctx.rideId()),
                rideRepository.findVisibleHostPhone(ctx.rideId(), ctx.callerRiderId()),
                notificationRepository
                        .findLatestChangeSummaryForRide(ctx.rideId(), ctx.callerRiderId(), summary.creatorId())
                        .orElse(null)
        ));
    }
}

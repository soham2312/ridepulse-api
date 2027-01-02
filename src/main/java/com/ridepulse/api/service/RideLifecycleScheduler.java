package com.ridepulse.api.service;

import com.ridepulse.api.event.RidesAutoStartedEvent;
import com.ridepulse.api.repository.RideRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Automatically transitions {@code planned} rides into {@code active} ("Ongoing Now")
 * once {@code start_time + 30 minutes <= now()} (i.e. 30-minute post-rollout grace window),
 * so trips don't stay stuck in Upcoming if the host forgets to tap Start Ride.
 */
@Component
public class RideLifecycleScheduler {

    private static final Logger log = LoggerFactory.getLogger(RideLifecycleScheduler.class);

    private final RideRepository rideRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final int graceMinutes;

    public RideLifecycleScheduler(
            RideRepository rideRepository,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.rides.auto-start-grace-minutes:30}") int graceMinutes
    ) {
        this.rideRepository = rideRepository;
        this.eventPublisher = eventPublisher;
        this.graceMinutes = Math.max(0, graceMinutes);
    }

    @Scheduled(cron = "${app.rides.auto-start-cron:0 */5 * * * *}")
    @Transactional
    public int autoStartDueRides() {
        List<Long> activatedIds = rideRepository.autoActivateDuePlannedRideIds(graceMinutes);
        if (!activatedIds.isEmpty()) {
            log.info(
                    "Auto-started {} planned ride(s) past {}m post-rollout grace window",
                    activatedIds.size(),
                    graceMinutes
            );
            eventPublisher.publishEvent(new RidesAutoStartedEvent(activatedIds));
        }
        return activatedIds.size();
    }
}

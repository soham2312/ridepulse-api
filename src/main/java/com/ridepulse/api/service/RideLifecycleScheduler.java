package com.ridepulse.api.service;

import com.ridepulse.api.repository.RideRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Automatically transitions {@code planned} rides whose {@code start_time} has arrived
 * into {@code active} ("Ongoing Now") so trips never remain stuck in Upcoming if the host
 * is already on the road.
 */
@Component
public class RideLifecycleScheduler {

    private static final Logger log = LoggerFactory.getLogger(RideLifecycleScheduler.class);

    private final RideRepository rideRepository;

    public RideLifecycleScheduler(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Scheduled(cron = "${app.rides.auto-start-cron:0 */5 * * * *}")
    @Transactional
    public int autoStartDueRides() {
        int activated = rideRepository.autoActivateDuePlannedRides();
        if (activated > 0) {
            log.info("Auto-started {} planned ride(s) whose start_time has arrived", activated);
        }
        return activated;
    }
}

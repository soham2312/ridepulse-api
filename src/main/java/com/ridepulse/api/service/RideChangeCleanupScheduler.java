package com.ridepulse.api.service;

import com.ridepulse.api.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Scheduled maintenance job that purges {@code public.ride_change_events} (and cascaded
 * {@code public.notifications}) once a completed ride has passed its 24-hour grace window.
 */
@Component
public class RideChangeCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(RideChangeCleanupScheduler.class);

    private final NotificationRepository notificationRepository;
    private final int graceHours;

    public RideChangeCleanupScheduler(
            NotificationRepository notificationRepository,
            @Value("${app.notifications.cleanup-grace-hours:24}") int graceHours
    ) {
        this.notificationRepository = notificationRepository;
        this.graceHours = Math.max(0, graceHours);
    }

    @Scheduled(cron = "${app.notifications.cleanup-cron:0 0 * * * *}")
    @Transactional
    public int purgeExpiredCompletedRideChangeEvents() {
        int deletedEvents = notificationRepository.purgeCompletedRideChangeEventsOlderThanHours(graceHours);
        int deletedNotifs = notificationRepository.purgeCompletedRideNotificationsOlderThanHours(graceHours);
        if (deletedEvents > 0 || deletedNotifs > 0) {
            log.info(
                    "Purged {} completed-ride change event(s) and {} remaining notification(s) older than {}h",
                    deletedEvents,
                    deletedNotifs,
                    graceHours
            );
        }
        return deletedEvents;
    }
}

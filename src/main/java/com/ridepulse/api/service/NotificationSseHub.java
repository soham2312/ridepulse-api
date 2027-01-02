package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Thread-safe in-memory SSE subscription hub keyed by {@code riderId}.
 * Supports multiple concurrent tabs/devices per rider and fans out live
 * trip-change notifications and host roll-call tally refreshes after DB commit.
 */
@Component
public class NotificationSseHub {

    private static final Logger log = LoggerFactory.getLogger(NotificationSseHub.class);
    private static final long EMITTER_TIMEOUT_MS = 30L * 60L * 1000L; // 30 minutes

    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>> emittersByRider =
            new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long riderId) {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        emittersByRider
                .computeIfAbsent(riderId, id -> new CopyOnWriteArrayList<>())
                .add(emitter);

        Runnable cleanup = () -> removeEmitter(riderId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(() -> {
            cleanup.run();
            emitter.complete();
        });
        emitter.onError(ex -> cleanup.run());

        try {
            emitter.send(
                    SseEmitter.event()
                            .name("connected")
                            .data(
                                    Map.of(
                                            "riderId", riderId,
                                            "connectedAt", Instant.now().toString()
                                    ),
                                    MediaType.APPLICATION_JSON
                            )
            );
        } catch (IOException ex) {
            cleanup.run();
            emitter.complete();
        }

        return emitter;
    }

    public void pushNotifications(List<NotificationDto> notifications) {
        if (notifications == null || notifications.isEmpty()) {
            return;
        }
        for (NotificationDto notification : notifications) {
            pushNotification(notification.recipientRiderId(), notification);
        }
    }

    public void pushNotification(Long recipientRiderId, NotificationDto notification) {
        if (recipientRiderId == null || notification == null) {
            return;
        }
        CopyOnWriteArrayList<SseEmitter> emitters = emittersByRider.get(recipientRiderId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(
                        SseEmitter.event()
                                .id(String.valueOf(notification.id()))
                                .name("notification")
                                .data(notification, MediaType.APPLICATION_JSON)
                );
            } catch (Exception ex) {
                removeEmitter(recipientRiderId, emitter);
            }
        }
    }

    public void pushRideTallyRefresh(Long hostRiderId, Long rideId, Long changeEventId) {
        if (hostRiderId == null || rideId == null) {
            return;
        }
        CopyOnWriteArrayList<SseEmitter> emitters = emittersByRider.get(hostRiderId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        Map<String, Object> payload = Map.of(
                "rideId", rideId,
                "changeEventId", changeEventId != null ? changeEventId : 0L,
                "updatedAt", Instant.now().toString()
        );
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(
                        SseEmitter.event()
                                .name("ride_tally_updated")
                                .data(payload, MediaType.APPLICATION_JSON)
                );
            } catch (Exception ex) {
                removeEmitter(hostRiderId, emitter);
            }
        }
    }

    @Scheduled(fixedRate = 25000)
    public void sendKeepaliveHeartbeats() {
        if (emittersByRider.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, CopyOnWriteArrayList<SseEmitter>> entry : emittersByRider.entrySet()) {
            Long riderId = entry.getKey();
            for (SseEmitter emitter : entry.getValue()) {
                try {
                    emitter.send(SseEmitter.event().comment("keepalive"));
                } catch (Exception ex) {
                    removeEmitter(riderId, emitter);
                }
            }
        }
    }

    public int activeConnectionCount(Long riderId) {
        CopyOnWriteArrayList<SseEmitter> list = emittersByRider.get(riderId);
        return list == null ? 0 : list.size();
    }

    private void removeEmitter(Long riderId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> list = emittersByRider.get(riderId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) {
                emittersByRider.remove(riderId, list);
            }
        }
        log.trace("Removed SSE emitter for rider={}", riderId);
    }
}

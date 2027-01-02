package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.DomainEventDto;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Real-time Server-Sent Events (SSE) hub for application-wide and rider-scoped domain events.
 * <ul>
 *   <li>Public viewers (guests) and authenticated riders receive global public entity events
 *       ({@code ride.created}, {@code ride.upserted}, {@code ride.deleted}, {@code rider.updated}, etc.).</li>
 *   <li>Authenticated riders additionally receive private account/social sync events across all
 *       open tabs and devices ({@code friendship.updated}, {@code notifications.synced}, etc.).</li>
 * </ul>
 */
@Component
public class DomainEventSseHub {

    private static final long EMITTER_TIMEOUT_MS = 30L * 60L * 1000L;

    private final CopyOnWriteArrayList<SseEmitter> guestEmitters = new CopyOnWriteArrayList<>();
    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>> emittersByRider =
            new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long optionalRiderId) {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        if (optionalRiderId != null) {
            emittersByRider
                    .computeIfAbsent(optionalRiderId, id -> new CopyOnWriteArrayList<>())
                    .add(emitter);
        } else {
            guestEmitters.add(emitter);
        }

        Runnable cleanup = () -> removeEmitter(optionalRiderId, emitter);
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
                                            "authenticated", optionalRiderId != null,
                                            "riderId", optionalRiderId != null ? optionalRiderId : 0L,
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

    public void broadcastGlobal(DomainEventDto event) {
        if (event == null) {
            return;
        }
        for (SseEmitter emitter : guestEmitters) {
            sendSafely(null, emitter, event);
        }
        for (Map.Entry<Long, CopyOnWriteArrayList<SseEmitter>> entry : emittersByRider.entrySet()) {
            Long riderId = entry.getKey();
            for (SseEmitter emitter : entry.getValue()) {
                sendSafely(riderId, emitter, event);
            }
        }
    }

    public void pushToRiders(Collection<Long> riderIds, DomainEventDto event) {
        if (event == null || riderIds == null || riderIds.isEmpty()) {
            return;
        }
        Set<Long> uniqueIds = new LinkedHashSet<>(riderIds);
        for (Long riderId : uniqueIds) {
            if (riderId == null) {
                continue;
            }
            CopyOnWriteArrayList<SseEmitter> emitters = emittersByRider.get(riderId);
            if (emitters == null || emitters.isEmpty()) {
                continue;
            }
            for (SseEmitter emitter : emitters) {
                sendSafely(riderId, emitter, event);
            }
        }
    }

    @Scheduled(fixedRate = 25000)
    public void sendKeepaliveHeartbeats() {
        for (SseEmitter emitter : guestEmitters) {
            try {
                emitter.send(SseEmitter.event().comment("keepalive"));
            } catch (Exception ex) {
                removeEmitter(null, emitter);
            }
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

    private void sendSafely(Long riderId, SseEmitter emitter, DomainEventDto event) {
        try {
            emitter.send(
                    SseEmitter.event()
                            .id(event.eventId())
                            .name("domain_event")
                            .data(event, MediaType.APPLICATION_JSON)
            );
        } catch (Exception ex) {
            removeEmitter(riderId, emitter);
        }
    }

    private void removeEmitter(Long riderId, SseEmitter emitter) {
        if (riderId == null) {
            guestEmitters.remove(emitter);
            return;
        }
        CopyOnWriteArrayList<SseEmitter> list = emittersByRider.get(riderId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) {
                emittersByRider.remove(riderId, list);
            }
        }
    }
}

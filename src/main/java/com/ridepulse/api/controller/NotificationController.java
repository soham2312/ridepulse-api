package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.NotificationFeedResponse;
import com.ridepulse.api.dto.ApiDtos.RespondNotificationRequest;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.WriteOperation;
import com.ridepulse.api.pipeline.core.WritePipelineOrchestrator;
import com.ridepulse.api.pipeline.notification.read.MarkNotificationReadCommand;
import com.ridepulse.api.pipeline.notification.readall.MarkAllNotificationsReadCommand;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeCommand;
import com.ridepulse.api.service.NotificationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final WritePipelineOrchestrator writePipeline;

    public NotificationController(
            NotificationService notificationService,
            WritePipelineOrchestrator writePipeline
    ) {
        this.notificationService = notificationService;
        this.writePipeline = writePipeline;
    }

    @GetMapping
    public ResponseEntity<NotificationFeedResponse> listMyNotifications(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return ResponseEntity.ok(notificationService.getMyNotifications(authHeader));
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamMyNotifications(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(value = "token", required = false) String token
    ) {
        return notificationService.streamMyNotifications(authHeader, token);
    }

    @PostMapping("/{notificationId}/respond")
    @WriteOperation(OperationType.RESPOND_TRIP_CHANGE)
    public ResponseEntity<NotificationDto> respondToTripChange(
            @PathVariable Long notificationId,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody RespondNotificationRequest request
    ) {
        NotificationDto updated = writePipeline.execute(
                OperationType.RESPOND_TRIP_CHANGE,
                new RespondTripChangeCommand(authHeader, notificationId, request)
        );
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{notificationId}/read")
    @WriteOperation(OperationType.MARK_NOTIFICATION_READ)
    public ResponseEntity<NotificationDto> markNotificationRead(
            @PathVariable Long notificationId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        NotificationDto updated = writePipeline.execute(
                OperationType.MARK_NOTIFICATION_READ,
                new MarkNotificationReadCommand(authHeader, notificationId)
        );
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/read-all")
    @WriteOperation(OperationType.MARK_ALL_NOTIFICATIONS_READ)
    public ResponseEntity<Map<String, Object>> markAllNotificationsRead(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        int updatedCount = writePipeline.execute(
                OperationType.MARK_ALL_NOTIFICATIONS_READ,
                new MarkAllNotificationsReadCommand(authHeader)
        );
        return ResponseEntity.ok(Map.of("markedRead", updatedCount));
    }
}

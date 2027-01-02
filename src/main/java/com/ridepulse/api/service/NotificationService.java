package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.NotificationFeedResponse;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.NotificationRepository.NotificationCounts;
import com.ridepulse.api.security.AuthResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@Service
public class NotificationService {

    private static final int DEFAULT_FEED_LIMIT = 50;

    private final AuthResolver authResolver;
    private final NotificationRepository notificationRepository;
    private final NotificationSseHub notificationSseHub;

    public NotificationService(
            AuthResolver authResolver,
            NotificationRepository notificationRepository,
            NotificationSseHub notificationSseHub
    ) {
        this.authResolver = authResolver;
        this.notificationRepository = notificationRepository;
        this.notificationSseHub = notificationSseHub;
    }

    @Transactional(readOnly = true)
    public NotificationFeedResponse getMyNotifications(String authHeader) {
        Long riderId = authResolver.requireRiderId(authHeader);
        NotificationCounts counts = notificationRepository.countUnreadAndPendingForRider(riderId);
        List<NotificationDto> items = notificationRepository.findNotificationsForRider(
                riderId,
                DEFAULT_FEED_LIMIT
        );
        return new NotificationFeedResponse(
                counts.unreadCount(),
                counts.pendingActionCount(),
                items
        );
    }

    public SseEmitter streamMyNotifications(String authHeader, String tokenQueryParam) {
        String effectiveAuthHeader = (authHeader != null && !authHeader.isBlank())
                ? authHeader
                : (tokenQueryParam != null && !tokenQueryParam.isBlank()
                    ? "Bearer " + tokenQueryParam.trim()
                    : null);
        Long riderId = authResolver.requireRiderId(effectiveAuthHeader);
        return notificationSseHub.subscribe(riderId);
    }
}

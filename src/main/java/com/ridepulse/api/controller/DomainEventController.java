package com.ridepulse.api.controller;

import com.ridepulse.api.security.AuthResolver;
import com.ridepulse.api.service.DomainEventSseHub;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/events")
public class DomainEventController {

    private final AuthResolver authResolver;
    private final DomainEventSseHub domainEventSseHub;

    public DomainEventController(
            AuthResolver authResolver,
            DomainEventSseHub domainEventSseHub
    ) {
        this.authResolver = authResolver;
        this.domainEventSseHub = domainEventSseHub;
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamDomainEvents(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long optionalRiderId = authResolver.optionalRiderId(authHeader);
        return domainEventSseHub.subscribe(optionalRiderId);
    }
}

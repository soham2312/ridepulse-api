package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.CreateOptionRequest;
import com.ridepulse.api.dto.ApiDtos.PreferenceCatalogResponse;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.repository.RidePulseRepository;
import com.ridepulse.api.security.AuthResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/preferences")
public class PreferenceController {

    private final RidePulseRepository repository;
    private final AuthResolver authResolver;

    public PreferenceController(RidePulseRepository repository, AuthResolver authResolver) {
        this.repository = repository;
        this.authResolver = authResolver;
    }

    @GetMapping
    public ResponseEntity<PreferenceCatalogResponse> getCatalog() {
        return ResponseEntity.ok(new PreferenceCatalogResponse(repository.findPreferenceCatalog()));
    }

    @PostMapping("/{categoryCode}/options")
    public ResponseEntity<PreferenceOptionDto> addOption(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable String categoryCode,
            @RequestBody CreateOptionRequest request
    ) {
        UUID riderId = authResolver.requireRiderId(authHeader);
        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("Option name is required");
        }
        RidePulseRepository.CreateOptionResult result = repository.createOrGetOption(
                categoryCode, request.name(), request.description(), riderId
        );
        return ResponseEntity
                .status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(result.option());
    }
}

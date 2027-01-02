package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.CreateOptionRequest;
import com.ridepulse.api.dto.ApiDtos.PreferenceCatalogResponse;
import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.service.PreferenceService;
import com.ridepulse.api.service.PreferenceService.CreateOptionOutcome;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/preferences")
public class PreferenceController {

    private final PreferenceService preferenceService;

    public PreferenceController(PreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @GetMapping
    public ResponseEntity<PreferenceCatalogResponse> getCatalog() {
        return ResponseEntity.ok(preferenceService.getCatalog());
    }

    @PostMapping("/{categoryCode}/options")
    public ResponseEntity<PreferenceOptionDto> addOption(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable String categoryCode,
            @RequestBody CreateOptionRequest request
    ) {
        CreateOptionOutcome result = preferenceService.addOption(authHeader, categoryCode, request);
        return ResponseEntity
                .status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(result.option());
    }
}

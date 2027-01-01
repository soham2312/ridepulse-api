package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.dto.ApiDtos.UpdatePreferencesRequest;
import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.repository.RidePulseRepository;
import com.ridepulse.api.security.AuthResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/riders")
public class RiderController {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,30}$");

    private final AuthResolver authResolver;
    private final RidePulseRepository repository;

    public RiderController(AuthResolver authResolver, RidePulseRepository repository) {
        this.authResolver = authResolver;
        this.repository = repository;
    }

    @GetMapping("/me")
    public ResponseEntity<RiderProfileResponse> getMe(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        UUID riderId = authResolver.requireRiderId(authHeader);
        RiderSummaryDto rider = repository.findRiderById(riderId)
                .orElseThrow(() -> new NoSuchElementException("Rider not found"));
        List<RiderPreferenceDto> prefs = repository.findRiderPreferences(riderId);
        return ResponseEntity.ok(toProfileResponse(rider, prefs));
    }

    @PutMapping("/me")
    public ResponseEntity<RiderProfileResponse> updateMe(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody UpdateRiderRequest request
    ) {
        UUID riderId = authResolver.requireRiderId(authHeader);
        if (request.username() == null || !USERNAME_PATTERN.matcher(request.username().trim()).matches()) {
            throw new IllegalArgumentException("Username must be 3-30 characters (letters, numbers, underscore)");
        }
        String username = request.username().trim();
        if (repository.isUsernameTakenByOther(username, riderId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
        }
        RiderSummaryDto updated = repository.updateRider(
                riderId,
                username,
                request.displayName() == null ? null : request.displayName().trim(),
                request.bikeModel() == null ? null : request.bikeModel().trim()
        );
        List<RiderPreferenceDto> prefs = repository.findRiderPreferences(riderId);
        return ResponseEntity.ok(toProfileResponse(updated, prefs));
    }

    @GetMapping("/me/preferences")
    public ResponseEntity<List<RiderPreferenceDto>> getMyPreferences(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        UUID riderId = authResolver.requireRiderId(authHeader);
        return ResponseEntity.ok(repository.findRiderPreferences(riderId));
    }

    @PutMapping("/me/preferences")
    public ResponseEntity<List<RiderPreferenceDto>> updateMyPreferences(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody UpdatePreferencesRequest request
    ) {
        UUID riderId = authResolver.requireRiderId(authHeader);
        List<RiderPreferenceDto> updated = repository.replaceRiderPreferences(riderId, request.optionIds());
        return ResponseEntity.ok(updated);
    }

    private RiderProfileResponse toProfileResponse(RiderSummaryDto rider, List<RiderPreferenceDto> prefs) {
        return new RiderProfileResponse(
                rider.id(),
                rider.username(),
                rider.displayName(),
                rider.avatarUrl(),
                rider.bikeModel(),
                rider.onboardingCompleted(),
                prefs
        );
    }
}

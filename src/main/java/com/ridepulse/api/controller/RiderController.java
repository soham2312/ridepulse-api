package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.PublicRiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.dto.ApiDtos.UpdatePreferencesRequest;
import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.dto.ApiDtos.UsernameAvailabilityResponse;
import com.ridepulse.api.repository.RidePulseRepository;
import com.ridepulse.api.security.AuthResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/riders")
public class RiderController {

    static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,30}$");
    private static final int MAX_AVATAR_LENGTH = 150_000;

    private final AuthResolver authResolver;
    private final RidePulseRepository repository;

    public RiderController(AuthResolver authResolver, RidePulseRepository repository) {
        this.authResolver = authResolver;
        this.repository = repository;
    }

    @GetMapping("/check-username")
    public ResponseEntity<UsernameAvailabilityResponse> checkUsername(
            @RequestParam String username,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        String candidate = username == null ? "" : username.trim();
        if (!USERNAME_PATTERN.matcher(candidate).matches()) {
            return ResponseEntity.ok(new UsernameAvailabilityResponse(
                    candidate,
                    false,
                    false,
                    "Use 3-30 letters, numbers, or underscores"
            ));
        }

        boolean taken;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                Long callerId = authResolver.requireRiderId(authHeader);
                taken = repository.isUsernameTakenByOther(candidate, callerId);
            } catch (Exception ignored) {
                taken = repository.isUsernameTaken(candidate);
            }
        } else {
            taken = repository.isUsernameTaken(candidate);
        }

        return ResponseEntity.ok(new UsernameAvailabilityResponse(
                candidate,
                true,
                !taken,
                taken ? "Handle is already taken" : "Handle is available"
        ));
    }

    @GetMapping("/public/{username}")
    public ResponseEntity<PublicRiderProfileResponse> getPublicProfile(
            @PathVariable String username,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        String candidate = validateAndNormalizeUsername(username);
        Long viewerId = authResolver.optionalRiderId(authHeader);
        return ResponseEntity.ok(repository.getPublicRiderProfileByUsername(candidate, viewerId));
    }

    @GetMapping("/me")
    public ResponseEntity<RiderProfileResponse> getMe(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long riderId = authResolver.requireRiderId(authHeader);
        return ResponseEntity.ok(repository.getRiderProfile(riderId));
    }

    @PutMapping("/me")
    public ResponseEntity<RiderProfileResponse> updateMe(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody UpdateRiderRequest request
    ) {
        Long riderId = authResolver.requireRiderId(authHeader);
        String username = validateAndNormalizeUsername(request.username());

        if (repository.isUsernameTakenByOther(username, riderId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
        }

        RiderSummaryDto current = repository.findRiderById(riderId)
                .orElseThrow(() -> new NoSuchElementException("Rider not found"));

        String nextAvatar = request.avatarUrl() == null
                ? current.avatarUrl()
                : validateAvatarUrl(request.avatarUrl());

        RiderSummaryDto updated = repository.updateRider(
                riderId,
                username,
                request.displayName() == null || request.displayName().isBlank()
                        ? null
                        : request.displayName().trim(),
                nextAvatar,
                request.bikeModel() == null || request.bikeModel().isBlank()
                        ? null
                        : request.bikeModel().trim()
        );
        List<RiderPreferenceDto> prefs = repository.findRiderPreferences(riderId);
        return ResponseEntity.ok(RidePulseRepository.toProfileResponse(updated, prefs));
    }

    @GetMapping("/me/preferences")
    public ResponseEntity<List<RiderPreferenceDto>> getMyPreferences(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long riderId = authResolver.requireRiderId(authHeader);
        return ResponseEntity.ok(repository.findRiderPreferences(riderId));
    }

    @PutMapping("/me/preferences")
    public ResponseEntity<List<RiderPreferenceDto>> updateMyPreferences(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody UpdatePreferencesRequest request
    ) {
        Long riderId = authResolver.requireRiderId(authHeader);
        List<RiderPreferenceDto> updated = repository.replaceRiderPreferences(riderId, request.optionIds());
        return ResponseEntity.ok(updated);
    }

    static String validateAndNormalizeUsername(String raw) {
        if (raw == null || !USERNAME_PATTERN.matcher(raw.trim()).matches()) {
            throw new IllegalArgumentException("Username must be 3-30 characters (letters, numbers, underscore)");
        }
        return raw.trim();
    }

    static String validateAvatarUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.length() > MAX_AVATAR_LENGTH) {
            throw new IllegalArgumentException("Avatar image data is too large (max 150 KB)");
        }
        boolean allowedScheme = trimmed.startsWith("https://")
                || trimmed.startsWith("http://")
                || trimmed.startsWith("data:image/png;")
                || trimmed.startsWith("data:image/jpeg;")
                || trimmed.startsWith("data:image/webp;")
                || trimmed.startsWith("data:image/svg+xml;");
        if (!allowedScheme) {
            throw new IllegalArgumentException("Avatar must be a valid image URL or PNG/JPEG/WebP/SVG image");
        }
        return trimmed;
    }
}

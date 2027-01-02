package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.PublicRiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.UpdatePreferencesRequest;
import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.dto.ApiDtos.UsernameAvailabilityResponse;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.WriteOperation;
import com.ridepulse.api.pipeline.core.WritePipelineOrchestrator;
import com.ridepulse.api.pipeline.rider.prefs.UpdateRiderPreferencesCommand;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileCommand;
import com.ridepulse.api.service.RiderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/riders")
public class RiderController {

    private final RiderService riderService;
    private final WritePipelineOrchestrator writePipeline;

    public RiderController(
            RiderService riderService,
            WritePipelineOrchestrator writePipeline
    ) {
        this.riderService = riderService;
        this.writePipeline = writePipeline;
    }

    @GetMapping("/check-username")
    public ResponseEntity<UsernameAvailabilityResponse> checkUsername(
            @RequestParam String username,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return ResponseEntity.ok(riderService.checkUsername(username, authHeader));
    }

    @GetMapping("/{riderId:\\d+}")
    public ResponseEntity<PublicRiderProfileResponse> getRiderProfileById(
            @PathVariable Long riderId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return ResponseEntity.ok(riderService.getRiderProfileById(riderId, authHeader));
    }

    @GetMapping("/me")
    public ResponseEntity<RiderProfileResponse> getMe(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return ResponseEntity.ok(riderService.getCurrentRider(authHeader));
    }

    @PutMapping("/me")
    @WriteOperation(OperationType.UPDATE_RIDER_PROFILE)
    public ResponseEntity<RiderProfileResponse> updateMe(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody UpdateRiderRequest request
    ) {
        RiderProfileResponse updated = writePipeline.execute(
                OperationType.UPDATE_RIDER_PROFILE,
                new UpdateRiderProfileCommand(authHeader, request)
        );
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/me/preferences")
    public ResponseEntity<List<RiderPreferenceDto>> getMyPreferences(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return ResponseEntity.ok(riderService.getMyPreferences(authHeader));
    }

    @PutMapping("/me/preferences")
    @WriteOperation(OperationType.UPDATE_RIDER_PREFERENCES)
    public ResponseEntity<List<RiderPreferenceDto>> updateMyPreferences(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody UpdatePreferencesRequest request
    ) {
        List<RiderPreferenceDto> prefs = writePipeline.execute(
                OperationType.UPDATE_RIDER_PREFERENCES,
                new UpdateRiderPreferencesCommand(authHeader, request)
        );
        return ResponseEntity.ok(prefs);
    }
}

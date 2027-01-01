package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.repository.RidePulseRepository;
import com.ridepulse.api.security.AuthResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rides")
public class RideController {

    private final RidePulseRepository repository;
    private final AuthResolver authResolver;

    public RideController(RidePulseRepository repository, AuthResolver authResolver) {
        this.repository = repository;
        this.authResolver = authResolver;
    }

    @GetMapping
    public ResponseEntity<List<RideSummaryDto>> listRides(
            @RequestParam(required = false, defaultValue = "all") String status,
            @RequestParam(required = false) String optionCode,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long viewerRiderId = authResolver.optionalRiderId(authHeader);
        return ResponseEntity.ok(repository.findRides(status, optionCode, viewerRiderId));
    }

    @GetMapping("/{rideId}")
    public ResponseEntity<RideDetailResponse> getRideDetail(
            @PathVariable Long rideId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long viewerRiderId = authResolver.optionalRiderId(authHeader);
        return ResponseEntity.ok(repository.getRideDetail(rideId, viewerRiderId));
    }

    @PostMapping
    public ResponseEntity<RideDetailResponse> createRide(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody CreateRideRequest request
    ) {
        Long creatorId = authResolver.requireRiderId(authHeader);
        RideDetailResponse created = repository.createRide(creatorId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/{rideId}/join")
    public ResponseEntity<RideDetailResponse> joinRide(
            @PathVariable Long rideId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long riderId = authResolver.requireRiderId(authHeader);
        return ResponseEntity.ok(repository.joinRide(rideId, riderId));
    }

    @DeleteMapping("/{rideId}/join")
    public ResponseEntity<RideDetailResponse> leaveRide(
            @PathVariable Long rideId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long riderId = authResolver.requireRiderId(authHeader);
        return ResponseEntity.ok(repository.leaveRide(rideId, riderId));
    }
}

package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideParticipantDto;
import com.ridepulse.api.dto.ApiDtos.RideStopDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.TransactionalWritePipeline;
import com.ridepulse.api.pipeline.ride.CreateRideContext;
import com.ridepulse.api.pipeline.ride.JoinRideContext;
import com.ridepulse.api.pipeline.ride.LeaveRideContext;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.security.AuthResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

@Service
public class RideService {

    private final AuthResolver authResolver;
    private final RideRepository rideRepository;
    private final TransactionalWritePipeline writePipeline;

    public RideService(
            AuthResolver authResolver,
            RideRepository rideRepository,
            TransactionalWritePipeline writePipeline
    ) {
        this.authResolver = authResolver;
        this.rideRepository = rideRepository;
        this.writePipeline = writePipeline;
    }

    @Transactional(readOnly = true)
    public List<RideSummaryDto> listRides(String status, String optionCode, String authHeader) {
        Long viewerRiderId = authResolver.optionalRiderId(authHeader);
        String normalizedStatus = (status == null || status.isBlank())
                ? "all"
                : status.trim().toLowerCase(Locale.ROOT);
        String normalizedOptionCode = (optionCode == null || optionCode.isBlank())
                ? null
                : optionCode.trim().toLowerCase(Locale.ROOT);
        return rideRepository.findRides(normalizedStatus, normalizedOptionCode, viewerRiderId);
    }

    @Transactional(readOnly = true)
    public RideDetailResponse getRideDetail(Long rideId, String authHeader) {
        Long viewerRiderId = authResolver.optionalRiderId(authHeader);
        RideSummaryDto summary = rideRepository.findRideSummaryById(rideId, viewerRiderId)
                .orElseThrow(() -> new NoSuchElementException("Ride not found"));
        List<RideParticipantDto> participants = rideRepository.findRideParticipants(rideId);
        List<RideStopDto> stops = rideRepository.findRideStops(rideId);
        return new RideDetailResponse(summary, participants, stops);
    }

    public RideDetailResponse createRide(String authHeader, CreateRideRequest request) {
        Long callerRiderId = authResolver.requireRiderId(authHeader);
        CreateRideContext initialContext = new CreateRideContext(callerRiderId, request);
        return writePipeline.execute(initialContext);
    }

    public RideDetailResponse joinRide(Long rideId, String authHeader) {
        Long callerRiderId = authResolver.requireRiderId(authHeader);
        JoinRideContext initialContext = new JoinRideContext(callerRiderId, rideId);
        return writePipeline.execute(initialContext);
    }

    public RideDetailResponse leaveRide(Long rideId, String authHeader) {
        Long callerRiderId = authResolver.requireRiderId(authHeader);
        LeaveRideContext initialContext = new LeaveRideContext(callerRiderId, rideId);
        return writePipeline.execute(initialContext);
    }
}

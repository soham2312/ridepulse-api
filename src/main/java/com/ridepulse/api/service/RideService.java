package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.RideChangeSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideParticipantDto;
import com.ridepulse.api.dto.ApiDtos.RideStopDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.repository.NotificationRepository;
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
    private final NotificationRepository notificationRepository;

    public RideService(
            AuthResolver authResolver,
            RideRepository rideRepository,
            NotificationRepository notificationRepository
    ) {
        this.authResolver = authResolver;
        this.rideRepository = rideRepository;
        this.notificationRepository = notificationRepository;
    }

    @Transactional(readOnly = true)
    public List<RideSummaryDto> listRides(String status, String optionCode, String authHeader) {
        return listRides(status, optionCode, false, null, authHeader);
    }

    @Transactional(readOnly = true)
    public List<RideSummaryDto> listRides(
            String status,
            String optionCode,
            Boolean friendsOnly,
            String sort,
            String authHeader
    ) {
        Long viewerRiderId = authResolver.optionalRiderId(authHeader);
        String normalizedStatus = (status == null || status.isBlank())
                ? "all"
                : status.trim().toLowerCase(Locale.ROOT);
        String normalizedOptionCode = (optionCode == null || optionCode.isBlank())
                ? null
                : optionCode.trim().toLowerCase(Locale.ROOT);
        String normalizedSort = (sort == null || sort.isBlank())
                ? null
                : sort.trim().toLowerCase(Locale.ROOT);
        boolean effectiveFriendsOnly = Boolean.TRUE.equals(friendsOnly);
        return rideRepository.findRides(
                normalizedStatus,
                normalizedOptionCode,
                viewerRiderId,
                effectiveFriendsOnly,
                normalizedSort
        );
    }

    @Transactional(readOnly = true)
    public RideDetailResponse getRideDetail(Long rideId, String authHeader) {
        Long viewerRiderId = authResolver.optionalRiderId(authHeader);
        RideSummaryDto summary = rideRepository.findRideSummaryById(rideId, viewerRiderId)
                .orElseThrow(() -> new NoSuchElementException("Ride not found"));
        List<RideParticipantDto> participants = rideRepository.findRideParticipants(rideId);
        List<RideStopDto> stops = rideRepository.findRideStops(rideId);
        String visibleHostPhone = rideRepository.findVisibleHostPhone(rideId, viewerRiderId);
        RideChangeSummaryDto latestChange = notificationRepository
                .findLatestChangeSummaryForRide(rideId, viewerRiderId, summary.creatorId())
                .orElse(null);
        return new RideDetailResponse(summary, participants, stops, visibleHostPhone, latestChange);
    }
}

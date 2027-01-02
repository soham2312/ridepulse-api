package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.PublicRiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.dto.ApiDtos.UsernameAvailabilityResponse;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.security.AuthResolver;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class RiderService {

    private final AuthResolver authResolver;
    private final RiderRepository riderRepository;
    private final RideRepository rideRepository;

    public RiderService(
            AuthResolver authResolver,
            RiderRepository riderRepository,
            RideRepository rideRepository
    ) {
        this.authResolver = authResolver;
        this.riderRepository = riderRepository;
        this.rideRepository = rideRepository;
    }

    @Transactional(readOnly = true)
    public UsernameAvailabilityResponse checkUsername(String username, String authHeader) {
        String candidate = username == null ? "" : username.trim();
        if (!RiderValidator.isValidUsername(candidate)) {
            return new UsernameAvailabilityResponse(
                    candidate,
                    false,
                    false,
                    "Use 3-30 letters, numbers, or underscores"
            );
        }
        Long callerId = authResolver.optionalRiderId(authHeader);
        boolean taken = callerId != null
                ? riderRepository.existsByUsernameIgnoreCaseAndIdNot(candidate, callerId)
                : riderRepository.existsByUsernameIgnoreCase(candidate);
        return new UsernameAvailabilityResponse(
                candidate,
                true,
                !taken,
                taken ? "Handle is already taken" : "Handle is available"
        );
    }

    @Transactional(readOnly = true)
    public PublicRiderProfileResponse getRiderProfileById(Long targetRiderId, String authHeader) {
        RiderSummaryDto rider = riderRepository.findById(targetRiderId)
                .orElseThrow(() -> new NoSuchElementException("Rider not found"));
        Long viewerId = authResolver.optionalRiderId(authHeader);
        if (viewerId == null) {
            return new PublicRiderProfileResponse(
                    rider.id(),
                    rider.username(),
                    rider.displayName(),
                    rider.avatarUrl(),
                    rider.bikeModel(),
                    rider.createdAt(),
                    List.of(),
                    List.of()
            );
        }
        List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(rider.id());
        List<RideSummaryDto> rides = rideRepository.findRidesForRider(rider.id(), viewerId);
        return new PublicRiderProfileResponse(
                rider.id(),
                rider.username(),
                rider.displayName(),
                rider.avatarUrl(),
                rider.bikeModel(),
                rider.createdAt(),
                prefs,
                rides
        );
    }

    @Transactional(readOnly = true)
    public RiderProfileResponse getCurrentRider(String authHeader) {
        Long riderId = authResolver.requireRiderId(authHeader);
        RiderSummaryDto rider = riderRepository.findById(riderId)
                .orElseThrow(() -> new NoSuchElementException("Rider not found"));
        List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(riderId);
        return toProfileResponse(rider, prefs);
    }

    @Transactional(readOnly = true)
    public List<RiderPreferenceDto> getMyPreferences(String authHeader) {
        Long riderId = authResolver.requireRiderId(authHeader);
        return riderRepository.findRiderPreferences(riderId);
    }

    public static RiderProfileResponse toProfileResponse(
            RiderSummaryDto rider,
            List<RiderPreferenceDto> prefs
    ) {
        return new RiderProfileResponse(
                rider.id(),
                rider.username(),
                rider.displayName(),
                rider.avatarUrl(),
                rider.bikeModel(),
                rider.onboardingCompleted(),
                rider.createdAt(),
                prefs
        );
    }
}

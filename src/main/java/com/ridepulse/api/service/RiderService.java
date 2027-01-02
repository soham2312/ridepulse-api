package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.PublicRiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.dto.ApiDtos.UpdatePreferencesRequest;
import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.dto.ApiDtos.UsernameAvailabilityResponse;
import com.ridepulse.api.pipeline.EndpointPipelineSpec;
import com.ridepulse.api.pipeline.OperationType;
import com.ridepulse.api.pipeline.PipelineExecutor;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class RiderService {

    private record PreparedRiderUpdate(
            String username,
            String displayName,
            boolean keepExistingAvatar,
            String validatedAvatarUrl,
            String bikeModel
    ) {}

    private final PipelineExecutor pipelineExecutor;
    private final RiderRepository riderRepository;
    private final PreferenceRepository preferenceRepository;
    private final RideRepository rideRepository;

    public RiderService(
            PipelineExecutor pipelineExecutor,
            RiderRepository riderRepository,
            PreferenceRepository preferenceRepository,
            RideRepository rideRepository
    ) {
        this.pipelineExecutor = pipelineExecutor;
        this.riderRepository = riderRepository;
        this.preferenceRepository = preferenceRepository;
        this.rideRepository = rideRepository;
    }

    public UsernameAvailabilityResponse checkUsername(String username, String authHeader) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("riders.checkUsername", OperationType.READ_ONLY)
                        .optionalAuth(authHeader)
                        .prepare(ctx -> username == null ? "" : username.trim())
                        .executeDb(ctx -> {
                            String candidate = ctx.payload();
                            if (!RiderValidator.isValidUsername(candidate)) {
                                return new UsernameAvailabilityResponse(
                                        candidate,
                                        false,
                                        false,
                                        "Use 3-30 letters, numbers, or underscores"
                                );
                            }
                            Long callerId = ctx.callerRiderId();
                            boolean taken = callerId != null
                                    ? riderRepository.existsByUsernameIgnoreCaseAndIdNot(candidate, callerId)
                                    : riderRepository.existsByUsernameIgnoreCase(candidate);
                            return new UsernameAvailabilityResponse(
                                    candidate,
                                    true,
                                    !taken,
                                    taken ? "Handle is already taken" : "Handle is available"
                            );
                        })
                        .build()
        );
    }

    public PublicRiderProfileResponse getRiderProfileById(Long targetRiderId, String authHeader) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("riders.getPublicById", OperationType.READ_ONLY)
                        .optionalAuth(authHeader)
                        .executeDb(ctx -> {
                            RiderSummaryDto rider = riderRepository.findById(targetRiderId)
                                    .orElseThrow(() -> new NoSuchElementException("Rider not found"));
                            Long viewerId = ctx.callerRiderId();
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
                        })
                        .build()
        );
    }

    public RiderProfileResponse getCurrentRider(String authHeader) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("riders.getMe", OperationType.READ_ONLY)
                        .requireAuth(authHeader)
                        .executeDb(ctx -> {
                            Long riderId = ctx.callerRiderId();
                            RiderSummaryDto rider = riderRepository.findById(riderId)
                                    .orElseThrow(() -> new NoSuchElementException("Rider not found"));
                            List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(riderId);
                            return toProfileResponse(rider, prefs);
                        })
                        .build()
        );
    }

    public RiderProfileResponse updateCurrentRider(String authHeader, UpdateRiderRequest request) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("riders.updateMe", OperationType.WRITE_TRANSACTIONAL)
                        .requireAuth(authHeader)
                        .prepare(ctx -> {
                            String username = RiderValidator.validateAndNormalizeUsername(request.username());
                            boolean keepExistingAvatar = request.avatarUrl() == null;
                            String validatedAvatar = keepExistingAvatar
                                    ? null
                                    : RiderValidator.validateAvatarUrl(request.avatarUrl());
                            return new PreparedRiderUpdate(
                                    username,
                                    RiderValidator.trimToNull(request.displayName()),
                                    keepExistingAvatar,
                                    validatedAvatar,
                                    RiderValidator.trimToNull(request.bikeModel())
                            );
                        })
                        .executeDb(ctx -> {
                            Long riderId = ctx.callerRiderId();
                            PreparedRiderUpdate input = ctx.payload();

                            if (riderRepository.existsByUsernameIgnoreCaseAndIdNot(input.username(), riderId)) {
                                throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
                            }

                            RiderSummaryDto current = riderRepository.findById(riderId)
                                    .orElseThrow(() -> new NoSuchElementException("Rider not found"));
                            String nextAvatar = input.keepExistingAvatar()
                                    ? current.avatarUrl()
                                    : input.validatedAvatarUrl();

                            int updatedRows = riderRepository.updateRider(
                                    riderId,
                                    input.username(),
                                    input.displayName(),
                                    nextAvatar,
                                    input.bikeModel()
                            );
                            if (updatedRows == 0) {
                                throw new NoSuchElementException("Rider not found");
                            }

                            RiderSummaryDto updated = riderRepository.findById(riderId)
                                    .orElseThrow(() -> new NoSuchElementException("Rider not found"));
                            List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(riderId);
                            return toProfileResponse(updated, prefs);
                        })
                        .build()
        );
    }

    public List<RiderPreferenceDto> getMyPreferences(String authHeader) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("riders.getMyPreferences", OperationType.READ_ONLY)
                        .requireAuth(authHeader)
                        .executeDb(ctx -> riderRepository.findRiderPreferences(ctx.callerRiderId()))
                        .build()
        );
    }

    public List<RiderPreferenceDto> updateMyPreferences(
            String authHeader,
            UpdatePreferencesRequest request
    ) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("riders.updateMyPreferences", OperationType.WRITE_TRANSACTIONAL)
                        .requireAuth(authHeader)
                        .prepare(ctx -> request.optionIds() == null
                                ? List.<Long>of()
                                : request.optionIds().stream().distinct().toList())
                        .executeDb(ctx -> {
                            Long riderId = ctx.callerRiderId();
                            List<Long> uniqueIds = ctx.payload();

                            if (!uniqueIds.isEmpty()) {
                                int validCount = preferenceRepository.countActiveOptionsByIds(uniqueIds);
                                if (validCount != uniqueIds.size()) {
                                    throw new IllegalArgumentException(
                                            "One or more preference optionIds are invalid or inactive"
                                    );
                                }
                            }

                            riderRepository.deleteRiderPreferences(riderId);
                            if (!uniqueIds.isEmpty()) {
                                riderRepository.insertRiderPreferencesBatch(riderId, uniqueIds);
                                riderRepository.markOnboardingCompleted(riderId);
                            }

                            return riderRepository.findRiderPreferences(riderId);
                        })
                        .build()
        );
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

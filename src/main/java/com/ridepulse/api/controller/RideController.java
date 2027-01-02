package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.CompleteRideRequest;
import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.InviteFriendsRequest;
import com.ridepulse.api.dto.ApiDtos.InviteFriendsResponse;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.UpdateRideRequest;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.WriteOperation;
import com.ridepulse.api.pipeline.core.WritePipelineOrchestrator;
import com.ridepulse.api.pipeline.ride.complete.CompleteRideCommand;
import com.ridepulse.api.pipeline.ride.create.CreateRideCommand;
import com.ridepulse.api.pipeline.ride.invite.InviteFriendsCommand;
import com.ridepulse.api.pipeline.ride.join.JoinRideCommand;
import com.ridepulse.api.pipeline.ride.leave.LeaveRideCommand;
import com.ridepulse.api.pipeline.ride.start.StartRideCommand;
import com.ridepulse.api.pipeline.ride.update.UpdateRideCommand;
import com.ridepulse.api.service.RideService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rides")
public class RideController {

    private final RideService rideService;
    private final WritePipelineOrchestrator writePipeline;

    public RideController(
            RideService rideService,
            WritePipelineOrchestrator writePipeline
    ) {
        this.rideService = rideService;
        this.writePipeline = writePipeline;
    }

    @GetMapping
    public ResponseEntity<List<RideSummaryDto>> listRides(
            @RequestParam(required = false, defaultValue = "all") String status,
            @RequestParam(required = false) String optionCode,
            @RequestParam(required = false) Boolean friendsOnly,
            @RequestParam(required = false) String sort,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        if (friendsOnly == null && (sort == null || sort.isBlank())) {
            return ResponseEntity.ok(rideService.listRides(status, optionCode, authHeader));
        }
        return ResponseEntity.ok(rideService.listRides(status, optionCode, friendsOnly, sort, authHeader));
    }

    @GetMapping("/{rideId}")
    public ResponseEntity<RideDetailResponse> getRideDetail(
            @PathVariable Long rideId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return ResponseEntity.ok(rideService.getRideDetail(rideId, authHeader));
    }

    @PostMapping
    @WriteOperation(OperationType.CREATE_RIDE)
    public ResponseEntity<RideDetailResponse> createRide(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody CreateRideRequest request
    ) {
        RideDetailResponse created = writePipeline.execute(
                OperationType.CREATE_RIDE,
                new CreateRideCommand(authHeader, request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{rideId}")
    @WriteOperation(OperationType.UPDATE_RIDE)
    public ResponseEntity<RideDetailResponse> updateRide(
            @PathVariable Long rideId,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody UpdateRideRequest request
    ) {
        RideDetailResponse updated = writePipeline.execute(
                OperationType.UPDATE_RIDE,
                new UpdateRideCommand(authHeader, rideId, request)
        );
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{rideId}/join")
    @WriteOperation(OperationType.JOIN_RIDE)
    public ResponseEntity<RideDetailResponse> joinRide(
            @PathVariable Long rideId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        RideDetailResponse detail = writePipeline.execute(
                OperationType.JOIN_RIDE,
                new JoinRideCommand(authHeader, rideId)
        );
        return ResponseEntity.ok(detail);
    }

    @DeleteMapping("/{rideId}/join")
    @WriteOperation(OperationType.LEAVE_RIDE)
    public ResponseEntity<RideDetailResponse> leaveRide(
            @PathVariable Long rideId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        RideDetailResponse detail = writePipeline.execute(
                OperationType.LEAVE_RIDE,
                new LeaveRideCommand(authHeader, rideId)
        );
        return ResponseEntity.ok(detail);
    }

    @PostMapping("/{rideId}/invite")
    @WriteOperation(OperationType.INVITE_FRIENDS_TO_RIDE)
    public ResponseEntity<InviteFriendsResponse> inviteFriends(
            @PathVariable Long rideId,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody(required = false) InviteFriendsRequest request
    ) {
        InviteFriendsResponse response = writePipeline.execute(
                OperationType.INVITE_FRIENDS_TO_RIDE,
                new InviteFriendsCommand(authHeader, rideId, request)
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{rideId}/start")
    @WriteOperation(OperationType.START_RIDE)
    public ResponseEntity<RideDetailResponse> startRide(
            @PathVariable Long rideId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        RideDetailResponse detail = writePipeline.execute(
                OperationType.START_RIDE,
                new StartRideCommand(authHeader, rideId)
        );
        return ResponseEntity.ok(detail);
    }

    @PostMapping("/{rideId}/complete")
    @WriteOperation(OperationType.COMPLETE_RIDE)
    public ResponseEntity<RideDetailResponse> completeRide(
            @PathVariable Long rideId,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody(required = false) CompleteRideRequest request
    ) {
        RideDetailResponse detail = writePipeline.execute(
                OperationType.COMPLETE_RIDE,
                new CompleteRideCommand(authHeader, rideId, request)
        );
        return ResponseEntity.ok(detail);
    }
}

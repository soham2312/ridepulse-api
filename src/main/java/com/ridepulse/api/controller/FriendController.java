package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.FriendSuggestionDto;
import com.ridepulse.api.dto.ApiDtos.FriendsOverviewResponse;
import com.ridepulse.api.dto.ApiDtos.FriendshipStatusResponse;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.WriteOperation;
import com.ridepulse.api.pipeline.core.WritePipelineOrchestrator;
import com.ridepulse.api.pipeline.friend.remove.RemoveFriendCommand;
import com.ridepulse.api.pipeline.friend.respond.RespondFriendRequestCommand;
import com.ridepulse.api.pipeline.friend.send.SendFriendRequestCommand;
import com.ridepulse.api.service.FriendService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/friends")
public class FriendController {

    private final FriendService friendService;
    private final WritePipelineOrchestrator writePipeline;

    public FriendController(
            FriendService friendService,
            WritePipelineOrchestrator writePipeline
    ) {
        this.friendService = friendService;
        this.writePipeline = writePipeline;
    }

    @GetMapping
    public ResponseEntity<FriendsOverviewResponse> getFriendsOverview(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return ResponseEntity.ok(friendService.getMyFriendsOverview(authHeader));
    }

    @GetMapping("/suggestions")
    public ResponseEntity<List<FriendSuggestionDto>> getSuggestions(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return ResponseEntity.ok(friendService.getSuggestions(authHeader));
    }

    @GetMapping("/status/{targetRiderId:\\d+}")
    public ResponseEntity<FriendshipStatusResponse> getFriendshipStatus(
            @PathVariable Long targetRiderId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        return ResponseEntity.ok(friendService.getFriendshipStatus(authHeader, targetRiderId));
    }

    @PostMapping("/{targetRiderId:\\d+}")
    @WriteOperation(OperationType.SEND_FRIEND_REQUEST)
    public ResponseEntity<FriendshipStatusResponse> sendFriendRequest(
            @PathVariable Long targetRiderId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        FriendshipStatusResponse result = writePipeline.execute(
                OperationType.SEND_FRIEND_REQUEST,
                new SendFriendRequestCommand(authHeader, targetRiderId)
        );
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{targetRiderId:\\d+}/accept")
    @WriteOperation(OperationType.RESPOND_FRIEND_REQUEST)
    public ResponseEntity<FriendshipStatusResponse> acceptFriendRequest(
            @PathVariable Long targetRiderId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        FriendshipStatusResponse result = writePipeline.execute(
                OperationType.RESPOND_FRIEND_REQUEST,
                new RespondFriendRequestCommand(authHeader, targetRiderId, "ACCEPT")
        );
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{targetRiderId:\\d+}/decline")
    @WriteOperation(OperationType.RESPOND_FRIEND_REQUEST)
    public ResponseEntity<FriendshipStatusResponse> declineFriendRequest(
            @PathVariable Long targetRiderId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        FriendshipStatusResponse result = writePipeline.execute(
                OperationType.RESPOND_FRIEND_REQUEST,
                new RespondFriendRequestCommand(authHeader, targetRiderId, "DECLINE")
        );
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{targetRiderId:\\d+}")
    @WriteOperation(OperationType.REMOVE_FRIEND)
    public ResponseEntity<FriendshipStatusResponse> removeFriend(
            @PathVariable Long targetRiderId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        FriendshipStatusResponse result = writePipeline.execute(
                OperationType.REMOVE_FRIEND,
                new RemoveFriendCommand(authHeader, targetRiderId, false)
        );
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{targetRiderId:\\d+}/block")
    @WriteOperation(OperationType.REMOVE_FRIEND)
    public ResponseEntity<FriendshipStatusResponse> blockRider(
            @PathVariable Long targetRiderId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        FriendshipStatusResponse result = writePipeline.execute(
                OperationType.REMOVE_FRIEND,
                new RemoveFriendCommand(authHeader, targetRiderId, true)
        );
        return ResponseEntity.ok(result);
    }
}

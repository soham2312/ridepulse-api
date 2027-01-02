package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.FriendRequestItemDto;
import com.ridepulse.api.dto.ApiDtos.FriendSuggestionDto;
import com.ridepulse.api.dto.ApiDtos.FriendSummaryDto;
import com.ridepulse.api.dto.ApiDtos.FriendsOverviewResponse;
import com.ridepulse.api.dto.ApiDtos.FriendshipStatusResponse;
import com.ridepulse.api.repository.FriendRepository;
import com.ridepulse.api.security.AuthResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FriendService {

    private static final int DEFAULT_SUGGESTIONS_LIMIT = 20;

    private final AuthResolver authResolver;
    private final FriendRepository friendRepository;

    public FriendService(AuthResolver authResolver, FriendRepository friendRepository) {
        this.authResolver = authResolver;
        this.friendRepository = friendRepository;
    }

    @Transactional(readOnly = true)
    public FriendsOverviewResponse getMyFriendsOverview(String authHeader) {
        Long callerId = authResolver.requireRiderId(authHeader);
        List<FriendSummaryDto> friends = friendRepository.findAcceptedFriends(callerId);
        List<FriendRequestItemDto> pending = friendRepository.findPendingRequests(callerId);
        List<FriendRequestItemDto> incoming = pending.stream()
                .filter(p -> "INCOMING".equals(p.direction()))
                .toList();
        List<FriendRequestItemDto> outgoing = pending.stream()
                .filter(p -> "OUTGOING".equals(p.direction()))
                .toList();
        return new FriendsOverviewResponse(friends, incoming, outgoing);
    }

    @Transactional(readOnly = true)
    public List<FriendSuggestionDto> getSuggestions(String authHeader) {
        Long callerId = authResolver.requireRiderId(authHeader);
        return friendRepository.findSuggestions(callerId, DEFAULT_SUGGESTIONS_LIMIT);
    }

    @Transactional(readOnly = true)
    public FriendshipStatusResponse getFriendshipStatus(String authHeader, Long targetRiderId) {
        Long callerId = authResolver.requireRiderId(authHeader);
        if (callerId.equals(targetRiderId)) {
            return new FriendshipStatusResponse(targetRiderId, "SELF");
        }
        String status = FriendRepository.mapStatusForCaller(
                friendRepository.findPair(callerId, targetRiderId),
                callerId
        );
        return new FriendshipStatusResponse(targetRiderId, status);
    }
}

package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.AuthenticateCallerStep;
import com.ridepulse.api.pipeline.core.ExecuteValidatorsStep;
import com.ridepulse.api.pipeline.core.PipelineStepFactory;
import com.ridepulse.api.pipeline.core.RecordingTransactionManager;
import com.ridepulse.api.pipeline.core.ValidatorFactory;
import com.ridepulse.api.pipeline.core.WritePipelineOrchestrator;
import com.ridepulse.api.pipeline.friend.remove.RemoveFriendContextFactory;
import com.ridepulse.api.pipeline.friend.remove.step.AssembleRemoveFriendResultStep;
import com.ridepulse.api.pipeline.friend.remove.step.ReadRemoveFriendDataStep;
import com.ridepulse.api.pipeline.friend.remove.step.WriteRemoveOrBlockFriendStep;
import com.ridepulse.api.pipeline.friend.respond.RespondFriendRequestContextFactory;
import com.ridepulse.api.pipeline.friend.respond.step.AssembleRespondFriendResultStep;
import com.ridepulse.api.pipeline.friend.respond.step.ReadRespondFriendDataStep;
import com.ridepulse.api.pipeline.friend.respond.step.WriteRespondFriendNotificationStep;
import com.ridepulse.api.pipeline.friend.respond.step.WriteRespondFriendRequestStep;
import com.ridepulse.api.pipeline.friend.send.SendFriendRequestContextFactory;
import com.ridepulse.api.pipeline.friend.send.step.AssembleSendFriendResultStep;
import com.ridepulse.api.pipeline.friend.send.step.ReadSendFriendDataStep;
import com.ridepulse.api.pipeline.friend.send.step.WriteSendFriendNotificationStep;
import com.ridepulse.api.pipeline.friend.send.step.WriteSendFriendRequestStep;
import com.ridepulse.api.repository.FriendRepository;
import com.ridepulse.api.repository.FriendRepository.FriendshipRow;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.security.AuthResolver;
import com.ridepulse.api.security.JwtService;
import com.ridepulse.api.service.FriendService;
import com.ridepulse.api.service.NotificationSseHub;
import com.ridepulse.api.validator.friend.remove.RemoveFriendBlockPermissionValidator;
import com.ridepulse.api.validator.friend.remove.RemoveFriendNotSelfValidator;
import com.ridepulse.api.validator.friend.remove.RemoveFriendTargetExistsValidator;
import com.ridepulse.api.validator.friend.respond.RespondFriendActionValidator;
import com.ridepulse.api.validator.friend.respond.RespondFriendPendingIncomingValidator;
import com.ridepulse.api.validator.friend.respond.RespondFriendTargetExistsValidator;
import com.ridepulse.api.validator.friend.send.SendFriendNotBlockedOrDuplicateValidator;
import com.ridepulse.api.validator.friend.send.SendFriendNotSelfValidator;
import com.ridepulse.api.validator.friend.send.SendFriendTargetExistsValidator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FriendController.class)
@Import({
        FriendService.class,
        NotificationSseHub.class,
        AuthResolver.class,
        WritePipelineOrchestrator.class,
        PipelineStepFactory.class,
        ValidatorFactory.class,
        AuthenticateCallerStep.class,
        ExecuteValidatorsStep.class,
        SendFriendRequestContextFactory.class,
        ReadSendFriendDataStep.class,
        WriteSendFriendRequestStep.class,
        WriteSendFriendNotificationStep.class,
        AssembleSendFriendResultStep.class,
        SendFriendNotSelfValidator.class,
        SendFriendTargetExistsValidator.class,
        SendFriendNotBlockedOrDuplicateValidator.class,
        RespondFriendRequestContextFactory.class,
        ReadRespondFriendDataStep.class,
        WriteRespondFriendRequestStep.class,
        WriteRespondFriendNotificationStep.class,
        AssembleRespondFriendResultStep.class,
        RespondFriendActionValidator.class,
        RespondFriendTargetExistsValidator.class,
        RespondFriendPendingIncomingValidator.class,
        RemoveFriendContextFactory.class,
        ReadRemoveFriendDataStep.class,
        WriteRemoveOrBlockFriendStep.class,
        AssembleRemoveFriendResultStep.class,
        RemoveFriendNotSelfValidator.class,
        RemoveFriendTargetExistsValidator.class,
        RemoveFriendBlockPermissionValidator.class,
        RecordingTransactionManager.class,
        ApiExceptionHandler.class
})
class FriendControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FriendRepository friendRepository;

    @MockitoBean
    private RiderRepository riderRepository;

    @MockitoBean
    private NotificationRepository notificationRepository;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void unauthenticatedFriendEndpointsReturn401() throws Exception {
        mockMvc.perform(get("/api/friends")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/friends/suggestions")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/friends/5")).andExpect(status().isUnauthorized());
    }

    @Test
    void cannotSendFriendRequestToSelf() throws Exception {
        when(jwtService.verifyAndExtractRiderId("valid-jwt")).thenReturn(10L);
        when(riderRepository.findById(10L)).thenReturn(Optional.of(
                new RiderSummaryDto(10L, "rider_ten", "Rider Ten", null, "Duke 390", true, "2027-01-01T00:00:00Z")
        ));

        mockMvc.perform(post("/api/friends/10")
                        .header("Authorization", "Bearer valid-jwt"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"));

        verify(friendRepository, never()).insertPendingRequest(any(), any(), any());
    }

    @Test
    void sendAndAcceptFriendRequestEmitsNotifications() throws Exception {
        when(jwtService.verifyAndExtractRiderId("jwt-10")).thenReturn(10L);
        when(jwtService.verifyAndExtractRiderId("jwt-20")).thenReturn(20L);

        RiderSummaryDto rider10 = new RiderSummaryDto(
                10L, "rider_ten", "Rider Ten", null, "Duke 390", true, "2027-01-01T00:00:00Z"
        );
        RiderSummaryDto rider20 = new RiderSummaryDto(
                20L, "rider_twenty", "Rider Twenty", null, "Shotgun 650", true, "2027-01-01T00:00:00Z"
        );
        when(riderRepository.findById(10L)).thenReturn(Optional.of(rider10));
        when(riderRepository.findById(20L)).thenReturn(Optional.of(rider20));
        when(friendRepository.findPair(10L, 20L)).thenReturn(Optional.empty());
        when(notificationRepository.insertRiderFriendNotification(
                eq(20L), eq(10L), eq("rider_ten"), eq("Rider Ten"),
                eq("FRIEND_REQUEST_RECEIVED"), any(), any()
        )).thenReturn(new NotificationDto(
                101L, 20L, null, null, null, "FRIEND_REQUEST_RECEIVED",
                10L, "rider_ten", "Rider Ten", "Friend request", "Msg",
                null, null, List.of(), "NONE", null, null, false, "2027-01-02T00:00:00Z", null
        ));

        mockMvc.perform(post("/api/friends/20")
                        .header("Authorization", "Bearer jwt-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetRiderId").value(20))
                .andExpect(jsonPath("$.status").value("PENDING_SENT"));

        verify(friendRepository).insertPendingRequest(10L, 20L, 10L);

        // Now Rider 20 accepts the incoming request from Rider 10
        when(friendRepository.findPair(20L, 10L)).thenReturn(Optional.of(
                new FriendshipRow(1L, 10L, 20L, 10L, "PENDING", Instant.now(), null)
        ));
        when(notificationRepository.insertRiderFriendNotification(
                eq(10L), eq(20L), eq("rider_twenty"), eq("Rider Twenty"),
                eq("FRIEND_REQUEST_ACCEPTED"), any(), any()
        )).thenReturn(new NotificationDto(
                102L, 10L, null, null, null, "FRIEND_REQUEST_ACCEPTED",
                20L, "rider_twenty", "Rider Twenty", "Accepted", "Msg",
                null, null, List.of(), "NONE", null, null, false, "2027-01-02T00:01:00Z", null
        ));

        mockMvc.perform(post("/api/friends/10/accept")
                        .header("Authorization", "Bearer jwt-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetRiderId").value(10))
                .andExpect(jsonPath("$.status").value("FRIENDS"));

        verify(friendRepository).acceptFriendship(20L, 10L);
        verify(notificationRepository).markFriendRequestsFromActorRead(20L, 10L);
    }
}

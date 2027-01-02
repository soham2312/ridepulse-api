package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.FieldChangeDto;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.AuthenticateCallerStep;
import com.ridepulse.api.pipeline.core.ExecuteValidatorsStep;
import com.ridepulse.api.pipeline.core.PipelineStepFactory;
import com.ridepulse.api.pipeline.core.RecordingTransactionManager;
import com.ridepulse.api.pipeline.core.ValidatorFactory;
import com.ridepulse.api.pipeline.core.WritePipelineOrchestrator;
import com.ridepulse.api.pipeline.notification.read.MarkNotificationReadContextFactory;
import com.ridepulse.api.pipeline.notification.read.step.AssembleMarkNotificationReadResultStep;
import com.ridepulse.api.pipeline.notification.read.step.ReadMarkNotificationDataStep;
import com.ridepulse.api.pipeline.notification.read.step.WriteMarkNotificationReadStep;
import com.ridepulse.api.pipeline.notification.readall.MarkAllNotificationsReadContextFactory;
import com.ridepulse.api.pipeline.notification.readall.step.AssembleMarkAllNotificationsReadResultStep;
import com.ridepulse.api.pipeline.notification.readall.step.WriteMarkAllNotificationsReadStep;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContextFactory;
import com.ridepulse.api.pipeline.notification.respond.step.AssembleRespondTripChangeResultStep;
import com.ridepulse.api.pipeline.notification.respond.step.BuildRespondTripChangeContextStep;
import com.ridepulse.api.pipeline.notification.respond.step.CalculateRespondTripChangeStep;
import com.ridepulse.api.pipeline.notification.respond.step.ReadRespondTripChangeDataStep;
import com.ridepulse.api.pipeline.notification.respond.step.WriteHostCallbackAlertStep;
import com.ridepulse.api.pipeline.notification.respond.step.WriteNotificationAgreementStep;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.NotificationRepository.NotificationCounts;
import com.ridepulse.api.repository.NotificationRepository.NotificationLookupRow;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.security.AuthResolver;
import com.ridepulse.api.security.JwtService;
import com.ridepulse.api.service.NotificationService;
import com.ridepulse.api.service.NotificationSseHub;
import com.ridepulse.api.validator.notification.read.MarkNotificationExistsValidator;
import com.ridepulse.api.validator.notification.read.MarkNotificationOwnerValidator;
import com.ridepulse.api.validator.notification.respond.RespondNotificationActionValidator;
import com.ridepulse.api.validator.notification.respond.RespondNotificationCallbackPayloadValidator;
import com.ridepulse.api.validator.notification.respond.RespondNotificationExistsValidator;
import com.ridepulse.api.validator.notification.respond.RespondNotificationOwnerValidator;
import com.ridepulse.api.validator.notification.respond.RespondNotificationTypeValidator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationController.class)
@Import({
        NotificationService.class,
        NotificationSseHub.class,
        AuthResolver.class,
        WritePipelineOrchestrator.class,
        PipelineStepFactory.class,
        ValidatorFactory.class,
        AuthenticateCallerStep.class,
        ExecuteValidatorsStep.class,
        RespondTripChangeContextFactory.class,
        BuildRespondTripChangeContextStep.class,
        ReadRespondTripChangeDataStep.class,
        CalculateRespondTripChangeStep.class,
        WriteNotificationAgreementStep.class,
        WriteHostCallbackAlertStep.class,
        AssembleRespondTripChangeResultStep.class,
        RespondNotificationExistsValidator.class,
        RespondNotificationOwnerValidator.class,
        RespondNotificationTypeValidator.class,
        RespondNotificationActionValidator.class,
        RespondNotificationCallbackPayloadValidator.class,
        MarkNotificationReadContextFactory.class,
        ReadMarkNotificationDataStep.class,
        WriteMarkNotificationReadStep.class,
        AssembleMarkNotificationReadResultStep.class,
        MarkNotificationExistsValidator.class,
        MarkNotificationOwnerValidator.class,
        MarkAllNotificationsReadContextFactory.class,
        WriteMarkAllNotificationsReadStep.class,
        AssembleMarkAllNotificationsReadResultStep.class,
        RecordingTransactionManager.class,
        ApiExceptionHandler.class
})
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationSseHub sseHub;

    @MockitoBean
    private NotificationRepository notificationRepository;

    @MockitoBean
    private RiderRepository riderRepository;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void unauthenticatedRequestsToNotificationsAndStreamReturn401() throws Exception {
        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/notifications/stream"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listMyNotificationsReturnsCountsAndStructuredDiffs() throws Exception {
        Long riderId = 21L;
        when(jwtService.verifyAndExtractRiderId("rider.jwt")).thenReturn(riderId);
        when(notificationRepository.countUnreadAndPendingForRider(riderId))
                .thenReturn(new NotificationCounts(2L, 1L));

        NotificationDto item = new NotificationDto(
                501L,
                riderId,
                9L,
                "Yercaud Sunrise Run",
                44L,
                "TRIP_UPDATED",
                3L,
                "soham_host",
                "Soham",
                "Trip Updated: Yercaud Sunrise Run",
                "@soham_host updated Start Time. Please confirm if you agree or request a callback.",
                "Shifted 45 mins for fog",
                "+919876543210",
                List.of(new FieldChangeDto("startTime", "Start Time", "2027-01-17T00:00:00Z", "2027-01-17T00:45:00Z")),
                "PENDING",
                null,
                null,
                false,
                "2027-01-02T01:40:00Z",
                null
        );
        when(notificationRepository.findNotificationsForRider(riderId, 50)).thenReturn(List.of(item));

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer rider.jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2))
                .andExpect(jsonPath("$.pendingActionCount").value(1))
                .andExpect(jsonPath("$.notifications[0].id").value(501))
                .andExpect(jsonPath("$.notifications[0].agreementStatus").value("PENDING"))
                .andExpect(jsonPath("$.notifications[0].hostPhone").value("+919876543210"))
                .andExpect(jsonPath("$.notifications[0].changes[0].field").value("startTime"));
    }

    @Test
    void respondCallbackUpdatesAgreementAndCreatesHostCallbackAlert() throws Exception {
        Long riderId = 22L;
        Long hostId = 3L;
        Long notifId = 600L;

        when(jwtService.verifyAndExtractRiderId("rider22.jwt")).thenReturn(riderId);
        when(notificationRepository.findNotificationForResponse(notifId)).thenReturn(
                Optional.of(new NotificationLookupRow(
                        notifId,
                        riderId,
                        9L,
                        "Yercaud Sunrise Run",
                        hostId,
                        44L,
                        "TRIP_UPDATED",
                        "PENDING"
                ))
        );
        when(riderRepository.findById(riderId)).thenReturn(
                Optional.of(new RiderSummaryDto(
                        riderId,
                        "rahul_adv",
                        "Rahul",
                        null,
                        "Himalayan 450",
                        true,
                        "2027-01-01T00:00:00Z"
                ))
        );

        NotificationDto hostAlert = new NotificationDto(
                601L,
                hostId,
                9L,
                "Yercaud Sunrise Run",
                44L,
                "CALLBACK_REQUESTED",
                riderId,
                "rahul_adv",
                "Rahul",
                "Callback Requested: Yercaud Sunrise Run",
                "@rahul_adv did not agree to the latest trip changes and requested a callback.",
                null,
                null,
                List.of(),
                "NONE",
                "+919900112233",
                "Call me about new rollout time",
                false,
                "2027-01-02T02:00:00Z",
                null
        );
        when(notificationRepository.insertHostCallbackNotification(
                eq(hostId),
                eq(riderId),
                eq("rahul_adv"),
                eq("Rahul"),
                eq(9L),
                eq("Yercaud Sunrise Run"),
                eq(44L),
                any(),
                any(),
                eq("+919900112233"),
                eq("Call me about new rollout time")
        )).thenReturn(hostAlert);

        NotificationDto updatedRiderNotif = new NotificationDto(
                notifId,
                riderId,
                9L,
                "Yercaud Sunrise Run",
                44L,
                "TRIP_UPDATED",
                hostId,
                "soham_host",
                "Soham",
                "Trip Updated: Yercaud Sunrise Run",
                "Updated",
                "Fog delay",
                "+919876543210",
                List.of(),
                "CALLBACK_REQUESTED",
                "+919900112233",
                "Call me about new rollout time",
                true,
                "2027-01-02T01:40:00Z",
                "2027-01-02T02:00:00Z"
        );
        when(notificationRepository.findNotificationDtoById(notifId, riderId))
                .thenReturn(Optional.of(updatedRiderNotif));

        sseHub.subscribe(hostId);
        assertEquals(1, sseHub.activeConnectionCount(hostId));

        mockMvc.perform(post("/api/notifications/600/respond")
                        .header("Authorization", "Bearer rider22.jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "REQUEST_CALLBACK",
                                  "callbackPhone": "+919900112233",
                                  "callbackNote": "Call me about new rollout time"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agreementStatus").value("CALLBACK_REQUESTED"))
                .andExpect(jsonPath("$.callbackPhone").value("+919900112233"))
                .andExpect(jsonPath("$.isRead").value(true));

        verify(notificationRepository).updateNotificationAgreementResponse(
                notifId,
                riderId,
                "CALLBACK_REQUESTED",
                "+919900112233",
                "Call me about new rollout time"
        );
    }

    @Test
    void respondingToAnotherRidersNotificationReturns403WithoutMutating() throws Exception {
        when(jwtService.verifyAndExtractRiderId("intruder.jwt")).thenReturn(99L);
        when(notificationRepository.findNotificationForResponse(600L)).thenReturn(
                Optional.of(new NotificationLookupRow(
                        600L,
                        22L,
                        9L,
                        "Yercaud Sunrise Run",
                        3L,
                        44L,
                        "TRIP_UPDATED",
                        "PENDING"
                ))
        );
        when(riderRepository.findById(99L)).thenReturn(
                Optional.of(new RiderSummaryDto(99L, "intruder", "Intruder", null, null, true, "2027-01-01T00:00:00Z"))
        );

        mockMvc.perform(post("/api/notifications/600/respond")
                        .header("Authorization", "Bearer intruder.jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"AGREE\"}"))
                .andExpect(status().isForbidden());

        verify(notificationRepository, never())
                .updateNotificationAgreementResponse(any(), any(), any(), any(), any());
    }
}

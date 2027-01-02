package com.ridepulse.api.controller;

import com.ridepulse.api.security.AuthResolver;
import com.ridepulse.api.security.JwtService;
import com.ridepulse.api.service.DomainEventSseHub;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DomainEventController.class)
@Import({
        DomainEventSseHub.class,
        AuthResolver.class,
        ApiExceptionHandler.class
})
class DomainEventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void allowsBothAnonymousGuestsAndAuthenticatedRidersToSubscribeToDomainEventStream() throws Exception {
        mockMvc.perform(get("/api/events/stream"))
                .andExpect(status().isOk());

        when(jwtService.verifyAndExtractRiderId("valid-jwt")).thenReturn(15L);
        mockMvc.perform(get("/api/events/stream")
                        .header("Authorization", "Bearer valid-jwt"))
                .andExpect(status().isOk());
    }
}

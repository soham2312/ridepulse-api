package com.ridepulse.api.controller;

import com.ridepulse.api.pipeline.PipelineExecutor;
import com.ridepulse.api.pipeline.RecordingTransactionManager;
import com.ridepulse.api.repository.HealthRepository;
import com.ridepulse.api.security.AuthResolver;
import com.ridepulse.api.service.HealthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HealthController.class)
@Import({HealthService.class, PipelineExecutor.class, RecordingTransactionManager.class})
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthResolver authResolver;

    @MockitoBean
    private HealthRepository healthRepository;

    @Test
    void healthReturnsConnectedWhenDatabaseResponds() throws Exception {
        when(healthRepository.ping()).thenReturn(true);

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.service").value("ridepulse-api"))
                .andExpect(jsonPath("$.database").value("connected"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void healthReturnsDisconnectedWhenDatabaseThrows() throws Exception {
        when(healthRepository.ping()).thenThrow(new RuntimeException("connection refused"));

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.service").value("ridepulse-api"))
                .andExpect(jsonPath("$.database").value("disconnected"))
                .andExpect(jsonPath("$.dbError").value("connection refused"));
    }
}

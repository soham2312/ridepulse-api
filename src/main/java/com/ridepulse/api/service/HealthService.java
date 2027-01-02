package com.ridepulse.api.service;

import com.ridepulse.api.pipeline.EndpointPipelineSpec;
import com.ridepulse.api.pipeline.OperationType;
import com.ridepulse.api.pipeline.PipelineExecutor;
import com.ridepulse.api.repository.HealthRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class HealthService {

    private final PipelineExecutor pipelineExecutor;
    private final HealthRepository healthRepository;

    public HealthService(PipelineExecutor pipelineExecutor, HealthRepository healthRepository) {
        this.pipelineExecutor = pipelineExecutor;
        this.healthRepository = healthRepository;
    }

    public Map<String, Object> checkHealth() {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("health.check", OperationType.DIAGNOSTIC)
                        .publicAccess()
                        .executeDb(ctx -> {
                            Map<String, Object> body = new LinkedHashMap<>();
                            body.put("status", "ok");
                            body.put("service", "ridepulse-api");
                            body.put("timestamp", Instant.now().toString());
                            try {
                                boolean ok = healthRepository.ping();
                                body.put("database", ok ? "connected" : "unknown");
                            } catch (Exception ex) {
                                body.put("database", "disconnected");
                                body.put("dbError", ex.getMessage());
                            }
                            return body;
                        })
                        .build()
        );
    }
}

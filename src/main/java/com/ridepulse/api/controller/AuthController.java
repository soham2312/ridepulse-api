package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.AuthSessionResponse;
import com.ridepulse.api.dto.ApiDtos.CompleteSignupRequest;
import com.ridepulse.api.dto.ApiDtos.GoogleAuthRequest;
import com.ridepulse.api.dto.ApiDtos.GoogleAuthResponse;
import com.ridepulse.api.pipeline.auth.signup.CompleteSignupCommand;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.WriteOperation;
import com.ridepulse.api.pipeline.core.WritePipelineOrchestrator;
import com.ridepulse.api.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final WritePipelineOrchestrator writePipeline;

    public AuthController(
            AuthService authService,
            WritePipelineOrchestrator writePipeline
    ) {
        this.authService = authService;
        this.writePipeline = writePipeline;
    }

    @PostMapping("/google")
    public ResponseEntity<GoogleAuthResponse> loginWithGoogle(@RequestBody GoogleAuthRequest request) {
        return ResponseEntity.ok(authService.loginWithGoogle(request));
    }

    @PostMapping("/complete-signup")
    @WriteOperation(OperationType.COMPLETE_SIGNUP)
    public ResponseEntity<AuthSessionResponse> completeSignup(@RequestBody CompleteSignupRequest request) {
        AuthSessionResponse session = writePipeline.execute(
                OperationType.COMPLETE_SIGNUP,
                new CompleteSignupCommand(request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(session);
    }
}

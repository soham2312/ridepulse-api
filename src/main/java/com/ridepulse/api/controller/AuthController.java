package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.AuthResponse;
import com.ridepulse.api.dto.ApiDtos.GoogleAuthRequest;
import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import com.ridepulse.api.repository.RidePulseRepository;
import com.ridepulse.api.security.GoogleTokenVerifier;
import com.ridepulse.api.security.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final GoogleTokenVerifier googleTokenVerifier;
    private final RidePulseRepository repository;
    private final JwtService jwtService;

    public AuthController(
            GoogleTokenVerifier googleTokenVerifier,
            RidePulseRepository repository,
            JwtService jwtService
    ) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.repository = repository;
        this.jwtService = jwtService;
    }

    @PostMapping("/google")
    public ResponseEntity<AuthResponse> loginWithGoogle(@RequestBody GoogleAuthRequest request) {
        GoogleUserInfo user = googleTokenVerifier.verify(request.idToken());
        RidePulseRepository.UpsertRiderResult result = repository.findOrCreateByGoogleSub(user);
        String token = jwtService.createToken(result.rider().id(), result.rider().username());
        return ResponseEntity.ok(new AuthResponse(token, result.isNew(), result.rider()));
    }
}

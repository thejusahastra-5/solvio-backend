package com.solvio.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.solvio.dto.ForgotPasswordRequest;
import com.solvio.dto.GoogleAuthRequest;
import com.solvio.dto.ResetPasswordRequest;
import com.solvio.service.AuthRecoveryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthRecoveryController {

    private final AuthRecoveryService authRecoveryService;

    public AuthRecoveryController(AuthRecoveryService authRecoveryService) {
        this.authRecoveryService = authRecoveryService;
    }

    @GetMapping("/oauth-config")
    public ResponseEntity<Map<String, Object>> getAuthConfig() {
        return ResponseEntity.ok(authRecoveryService.getAuthIntegrationConfig());
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.ok(authRecoveryService.requestPasswordResetOtp(request.getEmail()));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        return ResponseEntity.ok(
                authRecoveryService.resetPasswordWithOtp(
                        request.getEmail(),
                        request.getOtp(),
                        request.getNewPassword()
                )
        );
    }

    @PostMapping("/google")
    public ResponseEntity<Map<String, Object>> googleSignIn(
            @Valid @RequestBody GoogleAuthRequest request) {
        return ResponseEntity.ok(
                authRecoveryService.authenticateWithGoogle(request.getIdToken(), request.getRole())
        );
    }
}

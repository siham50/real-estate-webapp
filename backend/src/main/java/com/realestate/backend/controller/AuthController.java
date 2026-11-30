package com.realestate.backend.controller;

import com.realestate.backend.dto.AuthResponse;
import com.realestate.backend.dto.LoginRequest;
import com.realestate.backend.dto.RegisterRequest;
import com.realestate.backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final com.realestate.backend.service.GoogleAuthService challenges;

    @PostMapping("/register")
    public ResponseEntity<?> legacyRegister() {
        return ResponseEntity.status(409).body(Map.of("message",
                "Rechargez la page d’inscription pour vérifier votre adresse e-mail et créer votre compte."));
    }

    @PostMapping("/register/start")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        try {
            var response = challenges.startLocalRegistration(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", e.getMessage() != null ? e.getMessage() : "Erreur lors de l'inscription.",
                    "message", e.getMessage() != null ? e.getMessage() : "Erreur lors de l'inscription."
            ));
        }
    }

    public record RegistrationCompletion(String ticket, RegisterRequest profile) {}

    @PostMapping("/register/complete")
    public ResponseEntity<?> complete(@RequestBody RegistrationCompletion body) {
        try {
            return ResponseEntity.ok(challenges.finishLocalRegistration(body.ticket(), body.profile()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            AuthResponse response = authService.login(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", e.getMessage() != null ? e.getMessage() : "Identifiants invalides.",
                    "message", e.getMessage() != null ? e.getMessage() : "Identifiants invalides."
            ));
        }
    }
}

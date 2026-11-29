package com.realestate.backend.controller;

import com.realestate.backend.dto.AuthResponse;
import com.realestate.backend.dto.RegisterRequest;
import com.realestate.backend.service.GoogleAuthService;
import com.realestate.backend.service.RegistrationEmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth/google")
@RequiredArgsConstructor
public class GoogleAuthController {
    private final GoogleAuthService googleAuth;
    private final RegistrationEmailService mail;
    @Value("${urbanet.google.client-id}")
    private String clientId;

    public record Credential(String credential) {}
    public record Code(String challengeId, String code) {}
    public record Completion(String ticket, RegisterRequest profile) {}

    @GetMapping("/config")
    public Map<String, Object> config() {
        return Map.of("clientId", clientId, "registrationEnabled", !clientId.isBlank() && mail.configured());
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody Credential body) {
        return googleAuth.login(body.credential());
    }

    @PostMapping("/registration/start")
    public GoogleAuthService.Challenge start(@RequestBody Credential body) {
        return googleAuth.start(body.credential());
    }

    @PostMapping("/registration/verify")
    public Map<String, String> verify(@RequestBody Code body) {
        String ticket = googleAuth.verifyCode(body.challengeId(), body.code()).orElseThrow(() ->
                new IllegalArgumentException("Code incorrect ou expiré. Après cinq essais, demandez un nouveau code."));
        return Map.of("ticket", ticket);
    }

    @PostMapping("/registration/complete")
    public AuthResponse complete(@RequestBody Completion body) {
        return googleAuth.finish(body.ticket(), body.profile());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> invalid(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<?> unavailable() {
        return ResponseEntity.status(503).body(Map.of("message", "L’envoi du code est indisponible. Réessayez plus tard."));
    }

    @ExceptionHandler({DataIntegrityViolationException.class, ConcurrencyFailureException.class})
    public ResponseEntity<?> conflict() {
        return ResponseEntity.status(409).body(Map.of("message", "Impossible de finaliser cette demande. Vérifiez vos informations et réessayez."));
    }
}

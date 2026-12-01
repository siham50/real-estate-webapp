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
    public GoogleAuthService.Challenge login(@RequestBody Credential body) {
        return googleAuth.login(body.credential());
    }

    public record Ticket(String ticket) {}
    public record Password(String ticket, String password, String confirmation) {}
    public record EmailOwner(String password, String credential) {}
    public record EmailTarget(String proof, String email, String credential) {}
    public record ResetEmail(String email) {}

    @PostMapping("/reset/start")
    public Map<String, String> startReset(@RequestBody ResetEmail body) {
        return Map.of("challengeId", googleAuth.startPasswordReset(body.email()));
    }

    @PostMapping("/reset/complete")
    public void completeReset(@RequestBody Password body) {
        googleAuth.finishPasswordReset(body.ticket(), body.password(), body.confirmation());
    }

    @PostMapping("/email/confirm-owner")
    public GoogleAuthService.EmailProof confirmEmailOwner(java.security.Principal principal, @RequestBody EmailOwner body) {
        return googleAuth.confirmEmailOwner(principal.getName(), body.password(), body.credential());
    }

    @PostMapping("/email/google-owner/start")
    public GoogleAuthService.Challenge startGoogleEmailOwner(java.security.Principal principal, @RequestBody Credential body) {
        return googleAuth.startGoogleEmailOwner(principal.getName(), body.credential());
    }

    @PostMapping("/email/google-owner/complete")
    public GoogleAuthService.EmailProof completeGoogleEmailOwner(java.security.Principal principal, @RequestBody Ticket body) {
        return googleAuth.verifyGoogleEmailOwner(principal.getName(), body.ticket());
    }

    @PostMapping("/email/start")
    public GoogleAuthService.Challenge startEmail(java.security.Principal principal, @RequestBody EmailTarget body) {
        return googleAuth.startEmailChange(principal.getName(), body.proof(), body.email(), body.credential());
    }

    @PostMapping("/email/complete")
    public void completeEmail(java.security.Principal principal, @RequestBody Password body) {
        googleAuth.completeEmailChange(principal.getName(), body.ticket(), body.password(), body.confirmation());
    }

    @PostMapping("/login/complete")
    public AuthResponse completeLogin(@RequestBody Ticket body) {
        return googleAuth.completeLogin(body.ticket());
    }

    @PostMapping("/password/nonce")
    public Map<String,String> nonce(java.security.Principal principal) {
        return Map.of("nonce", googleAuth.passwordNonce(principal.getName()));
    }

    @PostMapping("/password/start")
    public GoogleAuthService.Challenge passwordStart(java.security.Principal principal, @RequestBody Credential body) {
        return googleAuth.startPassword(principal.getName(), body.credential());
    }

    public record CurrentPassword(String currentPassword) {}

    @PostMapping("/password/local/start")
    public GoogleAuthService.Challenge localPasswordStart(java.security.Principal principal, @RequestBody CurrentPassword body) {
        return googleAuth.startLocalPassword(principal.getName(), body.currentPassword());
    }

    @PostMapping("/password/complete")
    public void passwordComplete(java.security.Principal principal, @RequestBody Password body) {
        googleAuth.savePassword(principal.getName(), body.ticket(), body.password(), body.confirmation());
    }

    @PostMapping("/registration/start")
    public GoogleAuthService.Challenge start(@RequestBody Credential body) {
        return googleAuth.start(body.credential());
    }

    @PostMapping({"/registration/verify", "/verify"})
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

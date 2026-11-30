package com.realestate.backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class GoogleIdentityVerifier {
    private static final Set<String> ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");
    private final JwtDecoder decoder;
    private final String clientId;

    @Autowired
    public GoogleIdentityVerifier(@Value("${urbanet.google.client-id}") String clientId) {
        this(clientId, NimbusJwtDecoder.withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build());
    }

    GoogleIdentityVerifier(String clientId, JwtDecoder decoder) {
        this.clientId = clientId;
        this.decoder = decoder;
    }

    public record Identity(String subject, String email, String nonce) {
        public Identity(String subject, String email) { this(subject, email, null); }
    }

    public Identity verify(String credential) {
        if (clientId.isBlank() || credential == null || credential.isBlank() || credential.length() > 16384) {
            throw invalidCredential();
        }
        try {
            Jwt jwt = decoder.decode(credential);
            String email = jwt.getClaimAsString("email");
            String issuer = jwt.getClaimAsString("iss");
            String presenter = jwt.getClaimAsString("azp");
            if (issuer == null || !ISSUERS.contains(issuer) || jwt.getAudience() == null
                    || !jwt.getAudience().contains(clientId) || (presenter != null && !clientId.equals(presenter))
                    || jwt.getExpiresAt() == null || jwt.getSubject() == null || jwt.getSubject().isBlank()
                    || !Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
                    || email == null || email.isBlank() || email.length() > 100) {
                throw invalidCredential();
            }
            return new Identity(jwt.getSubject(), email, jwt.getClaimAsString("nonce"));
        } catch (JwtException e) {
            throw invalidCredential();
        }
    }

    private IllegalArgumentException invalidCredential() {
        return new IllegalArgumentException("La vérification Google a échoué. Choisissez à nouveau votre compte.");
    }
}

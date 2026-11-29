package com.realestate.backend.service;

import com.realestate.backend.dto.AuthResponse;
import com.realestate.backend.dto.RegisterRequest;
import com.realestate.backend.entity.GoogleRegistration;
import com.realestate.backend.repository.GoogleRegistrationRepository;
import com.realestate.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GoogleAuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final GoogleIdentityVerifier google;
    private final RegistrationEmailService mail;
    private final GoogleRegistrationRepository registrations;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthService auth;

    public record Challenge(String challengeId, String email) {}

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT1H")
    @Transactional
    public void purgeExpired() {
        registrations.deleteExpired(Instant.now());
    }

    public AuthResponse login(String credential) {
        var identity = google.verify(credential);
        var user = users.findByGoogleSubject(identity.subject()).orElseThrow(() ->
                new IllegalArgumentException("Aucun compte Urbanet associé à ce compte Google. Vérifiez votre choix ou inscrivez-vous."));
        return auth.signIn(user);
    }

    @Transactional
    public Challenge start(String credential) {
        var identity = google.verify(credential);
        if (users.findByGoogleSubject(identity.subject()).isPresent() || users.existsByEmail(identity.email())) {
            throw new IllegalArgumentException("Un compte Urbanet existe déjà. Utilisez votre mode de connexion habituel.");
        }
        GoogleRegistration pending = registrations.findBySubject(identity.subject()).orElseGet(GoogleRegistration::new);
        Instant now = Instant.now();
        if (pending.getSentAt() != null && now.isBefore(pending.getSentAt().plusSeconds(60))) {
            throw new IllegalArgumentException("Patientez une minute entre deux envois de code.");
        }
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        pending.setSubject(identity.subject());
        pending.setEmail(identity.email());
        pending.setChallengeId(UUID.randomUUID().toString());
        pending.setCodeHash(encoder.encode(code));
        pending.setAttempts(0);
        pending.setTicketHash(null);
        pending.setSentAt(now);
        pending.setExpiresAt(now.plusSeconds(600));
        registrations.saveAndFlush(pending);
        mail.sendCode(identity.email(), code);
        return new Challenge(pending.getChallengeId(), identity.email());
    }

    @Transactional
    public Optional<String> verifyCode(String challengeId, String code) {
        var pending = registrations.findByChallengeId(challengeId).orElse(null);
        if (pending == null || pending.getCodeHash() == null || pending.getAttempts() >= 5
                || !Instant.now().isBefore(pending.getExpiresAt())) return Optional.empty();
        pending.setAttempts(pending.getAttempts() + 1);
        if (code == null || !code.matches("[0-9]{6}") || !encoder.matches(code, pending.getCodeHash())) {
            return Optional.empty();
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String ticket = HexFormat.of().formatHex(bytes);
        pending.setCodeHash(null);
        pending.setTicketHash(hash(ticket));
        pending.setExpiresAt(Instant.now().plusSeconds(1800));
        return Optional.of(ticket);
    }

    @Transactional
    public AuthResponse finish(String ticket, RegisterRequest profile) {
        if (ticket == null || !ticket.matches("[0-9a-f]{64}")) throw invalidTicket();
        var pending = registrations.findByTicketHash(hash(ticket)).orElseThrow(this::invalidTicket);
        if (!Instant.now().isBefore(pending.getExpiresAt())) throw invalidTicket();
        if (profile == null || missing(profile.getFirstName()) || missing(profile.getLastName()) || missing(profile.getPhone())) {
            throw new IllegalArgumentException("Renseignez votre prénom, votre nom et votre téléphone.");
        }
        if ("PROFESSIONAL".equals(profile.getRole())) {
            if (missing(profile.getCompanyName()) || missing(profile.getRcNumber()) || missing(profile.getIceNumber())) {
                throw new IllegalArgumentException("Renseignez le nom de l’agence, le RC et l’ICE.");
            }
        } else if (!"CLIENT".equals(profile.getRole())) {
            throw new IllegalArgumentException("Choisissez un compte client ou agence.");
        }
        var response = auth.createGoogleAccount(profile, pending.getEmail(), pending.getSubject());
        registrations.delete(pending);
        return response;
    }

    private boolean missing(String value) {
        return value == null || value.isBlank();
    }

    private IllegalArgumentException invalidTicket() {
        return new IllegalArgumentException("La validation a expiré. Recommencez l’inscription avec Google.");
    }

    private String hash(String ticket) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(ticket.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

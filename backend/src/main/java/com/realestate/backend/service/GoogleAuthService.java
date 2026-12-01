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
    public record EmailProof(String proof, String nonce) {}

    @Transactional
    public String startPasswordReset(String email) {
        if (email == null || email.isBlank() || email.length() > 100) throw new IllegalArgumentException("Saisissez une adresse e-mail valide.");
        var user = users.findByEmailIgnoreCase(email.trim()).orElse(null);
        if (user == null || !user.isActive() || !user.hasUsablePassword()) return UUID.randomUUID().toString();
        var key = "password-reset:" + user.getId();
        var existing = registrations.findBySubject(key).orElse(null);
        if (existing != null && existing.getSentAt() != null && Instant.now().isBefore(existing.getSentAt().plusSeconds(60)))
            return UUID.randomUUID().toString();
        var challenge = issue(key, user.getEmail(), "PASSWORD_RESET");
        var pending = registrations.findBySubject(key).orElseThrow();
        pending.setOwnerRevision(user.revision());
        return challenge.challengeId();
    }

    @Transactional
    public void finishPasswordReset(String ticket, String password, String confirmation) {
        var pending = ticketFor(ticket, "PASSWORD_RESET");
        var user = users.findByEmailForUpdate(pending.getEmail()).orElseThrow(this::invalidTicket);
        if (!user.isActive() || !user.hasUsablePassword() || !pending.getSubject().equals("password-reset:" + user.getId())
                || !java.util.Objects.equals(pending.getOwnerRevision(), user.revision())) throw invalidTicket();
        if (password == null || password.isBlank() || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72 || !password.equals(confirmation))
            throw new IllegalArgumentException("Confirmez le mot de passe (8 caractères minimum, 72 octets maximum).");
        user.setPassword(encoder.encode(password));
        user.setLocalPasswordSet(true);
        user.setPasswordRevision(user.revision() + 1);
        user.setPasswordNonce(null);
        users.saveAndFlush(user);
        registrations.delete(pending);
        mail.passwordChanged(user.getEmail());
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT1H")
    @Transactional
    public void purgeExpired() {
        registrations.deleteExpired(Instant.now());
    }

    @Transactional
    public Challenge login(String credential) {
        var identity = google.verify(credential);
        var user = users.findByGoogleSubject(identity.subject()).orElseThrow(() ->
                new IllegalArgumentException("Aucun compte Urbanet associé à ce compte Google. Vérifiez votre choix ou inscrivez-vous."));
        if (!user.isActive()) throw new IllegalArgumentException("Compte désactivé.");
        return issue(user.getGoogleSubject(), user.getEmail(), "LOGIN");
    }

    @Transactional
    public Challenge start(String credential) {
        var identity = google.verify(credential);
        if (users.findByGoogleSubject(identity.subject()).isPresent() || users.existsByEmailIgnoreCase(identity.email())) {
            throw new IllegalArgumentException("Un compte Urbanet existe déjà. Utilisez votre mode de connexion habituel.");
        }
        return issue(identity.subject(), identity.email(), "REGISTER");
    }

    @Transactional
    public String passwordNonce(String email) {
        var user = users.findByEmailForUpdate(email).orElseThrow();
        if (user.getGoogleSubject() == null) throw invalidTicket();
        String nonce = UUID.randomUUID().toString();
        user.setPasswordNonce(nonce);
        return nonce;
    }

    @Transactional
    public Challenge startPassword(String email, String credential) {
        var identity = google.verify(credential);
        var user = users.findByEmailForUpdate(email).orElseThrow();
        if (!identity.subject().equals(user.getGoogleSubject()) || identity.nonce() == null
                || !identity.nonce().equals(user.getPasswordNonce())) throw invalidTicket();
        user.setPasswordNonce(null);
        return issue(identity.subject(), user.getEmail(), "PASSWORD");
    }

    @Transactional
    public Challenge startLocalRegistration(RegisterRequest profile) {
        if (profile == null || missing(profile.getEmail()) || missing(profile.getPassword())
                || missing(profile.getPhone()) || missing(profile.getFirstName()) || missing(profile.getLastName()))
            throw new IllegalArgumentException("Complétez le formulaire d’inscription.");
        String email = profile.getEmail().trim();
        try {
            var address = new jakarta.mail.internet.InternetAddress(email, true);
            address.validate();
            if (!email.equals(address.getAddress()) || address.isGroup() || email.length() > 100)
                throw new jakarta.mail.internet.AddressException();
        } catch (jakarta.mail.internet.AddressException ex) {
            throw new IllegalArgumentException("Adresse e-mail invalide.");
        }
        if (users.existsByEmailIgnoreCase(email)) throw new IllegalArgumentException("Cette adresse est déjà utilisée.");
        return issue("local-register:" + email.toLowerCase(Locale.ROOT), email, "LOCAL_REGISTER");
    }

    @Transactional
    public AuthResponse finishLocalRegistration(String ticket, RegisterRequest profile) {
        var pending = ticketFor(ticket, "LOCAL_REGISTER");
        if (profile == null || profile.getEmail() == null || !pending.getEmail().equals(profile.getEmail().trim()))
            throw invalidTicket();
        var response = auth.register(profile);
        registrations.delete(pending);
        return response;
    }

    @Transactional
    public Challenge startLocalPassword(String email, String currentPassword) {
        var user = users.findByEmailForUpdate(email).orElseThrow();
        if (user.getGoogleSubject() != null || currentPassword == null || !encoder.matches(currentPassword, user.getPassword()))
            throw new IllegalArgumentException("Le mot de passe actuel est incorrect.");
        return issue("local-password:" + user.getId(), user.getEmail(), "LOCAL_PASSWORD");
    }

    @Transactional
    public EmailProof confirmEmailOwner(String email, String password, String credential) {
        var user = users.findByEmailForUpdate(email).orElseThrow();
        if (user.getGoogleSubject() != null) throw invalidTicket();
        if (password == null || user.getPassword() == null
                || (!encoder.matches(password, user.getPassword())
                && (user.getPassword().startsWith("$2") || !user.getPassword().equals(password))))
            throw new IllegalArgumentException("Le mot de passe actuel est incorrect.");
        return createEmailProof(user);
    }

    @Transactional
    public Challenge startGoogleEmailOwner(String email, String credential) {
        var user = users.findByEmailForUpdate(email).orElseThrow();
        var identity = google.verify(credential);
        if (user.getGoogleSubject() == null || !identity.subject().equals(user.getGoogleSubject()))
            throw new IllegalArgumentException("Sélectionnez le compte Google actuellement associé à votre profil.");
        if (identity.nonce() == null || !identity.nonce().equals(user.getPasswordNonce()))
            throw new IllegalArgumentException("La vérification Google a expiré. Cliquez sur Annuler, puis recommencez.");
        user.setPasswordNonce(null);
        String key = "email-owner:" + user.getId();
        Challenge challenge = issue(key, user.getEmail(), "EMAIL_OWNER");
        var pending = registrations.findBySubject(key).orElseThrow();
        pending.setOwnerRevision(user.revision());
        return challenge;
    }

    @Transactional
    public EmailProof verifyGoogleEmailOwner(String email, String ticket) {
        var user = users.findByEmailForUpdate(email).orElseThrow();
        var pending = ticketFor(ticket, "EMAIL_OWNER");
        if (user.getGoogleSubject() == null || !pending.getSubject().equals("email-owner:" + user.getId())
                || !pending.getEmail().equals(user.getEmail())
                || !java.util.Objects.equals(pending.getOwnerRevision(), user.revision())) throw invalidTicket();
        registrations.delete(pending);
        return createEmailProof(user);
    }

    private EmailProof createEmailProof(com.realestate.backend.entity.User user) {
        String key = "email-change:" + user.getId();
        var pending = registrations.findBySubject(key).orElseGet(GoogleRegistration::new);
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String proof = HexFormat.of().formatHex(bytes);
        String nonce = UUID.randomUUID().toString();
        pending.setSubject(key);
        pending.setEmail(user.getEmail());
        pending.setPurpose("EMAIL_PROOF");
        pending.setChallengeId(UUID.randomUUID().toString());
        pending.setTicketHash(hash(proof));
        pending.setCodeHash(null);
        pending.setTargetSubject(null);
        pending.setTargetNonce(nonce);
        pending.setOwnerRevision(user.revision());
        pending.setExpiresAt(Instant.now().plusSeconds(600));
        pending.setSentAt(null);
        registrations.saveAndFlush(pending);
        return new EmailProof(proof, nonce);
    }

    @Transactional
    public Challenge startEmailChange(String email, String proof, String newEmail, String credential) {
        var user = users.findByEmailForUpdate(email).orElseThrow();
        var pending = ticketFor(proof, "EMAIL_PROOF");
        if (!pending.getSubject().equals("email-change:" + user.getId())
                || !java.util.Objects.equals(pending.getOwnerRevision(), user.revision())) throw invalidTicket();
        String targetSubject = null;
        String targetEmail;
        if (credential != null && !credential.isBlank()) {
            var identity = google.verify(credential);
            if (!pending.getTargetNonce().equals(identity.nonce())) throw invalidTicket();
            if (users.findByGoogleSubject(identity.subject()).isPresent())
                throw new IllegalArgumentException("Ce compte Google est déjà associé à un compte Urbanet.");
            targetSubject = identity.subject();
            targetEmail = identity.email();
        } else {
            targetEmail = newEmail == null ? "" : newEmail.trim();
            try {
                var address = new jakarta.mail.internet.InternetAddress(targetEmail, true);
                address.validate();
                if (!targetEmail.equals(address.getAddress()) || targetEmail.length() > 100 || address.isGroup())
                    throw new jakarta.mail.internet.AddressException();
            } catch (jakarta.mail.internet.AddressException ex) {
                throw new IllegalArgumentException("Adresse e-mail invalide.");
            }
        }
        if (users.findByEmailIgnoreCase(targetEmail).filter(existing -> !existing.getId().equals(user.getId())).isPresent()
                || (targetEmail.equalsIgnoreCase(user.getEmail()) && targetSubject == null))
            throw new IllegalArgumentException("Cette adresse e-mail est déjà associée à un compte.");
        pending.setTargetSubject(targetSubject);
        pending.setTargetNonce(null);
        pending.setTicketHash(null);
        pending.setEmail(targetEmail);
        pending.setPurpose("EMAIL_CHANGE");
        pending.setChallengeId(UUID.randomUUID().toString());
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        pending.setCodeHash(encoder.encode(code));
        pending.setAttempts(0);
        pending.setSentAt(Instant.now());
        pending.setExpiresAt(Instant.now().plusSeconds(600));
        registrations.saveAndFlush(pending);
        mail.sendCode(targetEmail, code, "EMAIL_CHANGE");
        return new Challenge(pending.getChallengeId(), targetEmail);
    }

    @Transactional
    public void completeEmailChange(String email, String ticket, String password, String confirmation) {
        var user = users.findByEmailForUpdate(email).orElseThrow();
        var pending = ticketFor(ticket, "EMAIL_CHANGE");
        if (!pending.getSubject().equals("email-change:" + user.getId())
                || !java.util.Objects.equals(pending.getOwnerRevision(), user.revision())) throw invalidTicket();
        if (users.findByEmailIgnoreCase(pending.getEmail()).filter(existing -> !existing.getId().equals(user.getId())).isPresent()
                || (pending.getTargetSubject() != null && users.findByGoogleSubject(pending.getTargetSubject()).isPresent()))
            throw new IllegalArgumentException("Cette adresse ou ce compte Google est déjà associé à un compte.");
        boolean hasPassword = user.hasUsablePassword();
        if (pending.getTargetSubject() == null && !hasPassword) {
            if (password == null || password.isBlank() || password.length() < 8
                    || password.getBytes(StandardCharsets.UTF_8).length > 72 || !password.equals(confirmation))
                throw new IllegalArgumentException("Confirmez un mot de passe de 8 caractères minimum.");
            user.setPassword(encoder.encode(password));
            hasPassword = true;
        }
        String oldEmail = user.getEmail();
        user.setEmail(pending.getEmail());
        user.setGoogleSubject(pending.getTargetSubject());
        user.setLocalPasswordSet(hasPassword);
        user.setPasswordRevision(user.revision() + 1);
        user.setPasswordNonce(null);
        users.saveAndFlush(user);
        registrations.delete(pending);
        mail.emailChanged(oldEmail);
    }

    private Challenge issue(String subject, String email, String purpose) {
        GoogleRegistration pending = registrations.findBySubject(subject).orElseGet(GoogleRegistration::new);
        Instant now = Instant.now();
        if (pending.getSentAt() != null && now.isBefore(pending.getSentAt().plusSeconds(60))) {
            throw new IllegalArgumentException("Patientez une minute entre deux envois de code.");
        }
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        pending.setSubject(subject);
        pending.setPurpose(purpose);
        pending.setEmail(email);
        pending.setChallengeId(UUID.randomUUID().toString());
        pending.setCodeHash(encoder.encode(code));
        pending.setAttempts(0);
        pending.setTicketHash(null);
        pending.setSentAt(now);
        pending.setExpiresAt(now.plusSeconds(600));
        registrations.saveAndFlush(pending);
        mail.sendCode(email, code, purpose);
        return new Challenge(pending.getChallengeId(), email);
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
        var pending = ticketFor(ticket, "REGISTER");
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

    private GoogleRegistration ticketFor(String ticket, String purpose) {
        if (ticket == null || !ticket.matches("[0-9a-f]{64}")) throw invalidTicket();
        var pending = registrations.findByTicketHash(hash(ticket)).orElseThrow(this::invalidTicket);
        if (!Instant.now().isBefore(pending.getExpiresAt())) throw invalidTicket();
        if (!purpose.equals(pending.getPurpose() == null ? "REGISTER" : pending.getPurpose())) throw invalidTicket();
        return pending;
    }

    @Transactional
    public AuthResponse completeLogin(String ticket) {
        var pending = ticketFor(ticket, "LOGIN");
        var user = users.findByGoogleSubject(pending.getSubject()).orElseThrow(this::invalidTicket);
        if (!pending.getEmail().equals(user.getEmail())) throw invalidTicket();
        registrations.delete(pending);
        return auth.signIn(user);
    }

    @Transactional
    public void savePassword(String email, String ticket, String password, String confirmation) {
        var user = users.findByEmailForUpdate(email).orElseThrow();
        boolean local = user.getGoogleSubject() == null;
        var pending = ticketFor(ticket, local ? "LOCAL_PASSWORD" : "PASSWORD");
        String subject = local ? "local-password:" + user.getId() : user.getGoogleSubject();
        if (!pending.getSubject().equals(subject) || !pending.getEmail().equals(email)) throw invalidTicket();
        if (password == null || password.isBlank() || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72 || !password.equals(confirmation))
            throw new IllegalArgumentException("Confirmez le mot de passe (8 caractères minimum, 72 octets maximum).");
        user.setPassword(encoder.encode(password));
        user.setLocalPasswordSet(true);
        user.setPasswordRevision(user.revision() + 1);
        users.saveAndFlush(user);
        registrations.delete(pending);
        mail.passwordChanged(email);
    }

    private boolean missing(String value) {
        return value == null || value.isBlank();
    }

    private IllegalArgumentException invalidTicket() {
        return new IllegalArgumentException("La validation est invalide ou expirée. Recommencez la vérification.");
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

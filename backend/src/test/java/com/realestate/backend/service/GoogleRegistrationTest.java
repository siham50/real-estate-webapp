package com.realestate.backend.service;

import com.realestate.backend.dto.RegisterRequest;
import com.realestate.backend.entity.GoogleRegistration;
import com.realestate.backend.repository.AgencyProfileRepository;
import com.realestate.backend.repository.GoogleRegistrationRepository;
import com.realestate.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:google-auth;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false",
        "spring.mail.host=smtp.example.test", "urbanet.mail.from=urbanet@example.test"
})
class GoogleRegistrationTest {
    @Test void passwordResetRequiresValidCodeAndRevokesSessions() throws Exception {
        when(mail.createMimeMessage()).thenAnswer(invocation -> new JavaMailSenderImpl().createMimeMessage());
        String email = UUID.randomUUID() + "@example.test";
        var profile = RegisterRequest.builder().role("CLIENT").firstName("A").lastName("B").phone("123")
                .email(email).password("Ancien123!").build();
        var account = auth.register(profile);
        String challenge = google.startPasswordReset(email);
        assertTrue(google.verifyCode(challenge, "00000x").isEmpty());
        String ticket = google.verifyCode(challenge, sentCode(email)).orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> google.finishPasswordReset(ticket, "Nouveau123!", "incorrect"));
        google.finishPasswordReset(ticket, "Nouveau123!", "Nouveau123!");
        assertThrows(IllegalArgumentException.class, () -> google.finishPasswordReset(ticket, "Nouveau123!", "Nouveau123!"));
        var login = new com.realestate.backend.dto.LoginRequest();
        login.setEmail(email);
        login.setPassword("Ancien123!");
        assertThrows(RuntimeException.class, () -> auth.login(login));
        login.setPassword("Nouveau123!");
        assertNotNull(auth.login(login).getToken());
        assertFalse(jwt.isTokenValid(account.getToken(), email, users.findByEmail(email).orElseThrow().revision()));
        assertTrue(google.verifyCode(google.startPasswordReset("absent@example.test"), "123456").isEmpty());
    }
    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"false,false", "false,true", "true,false", "true,true"})
    void changesEmailWithVerifiedOldIdentityAndNewEmail(boolean oldGoogle, boolean newGoogle) throws Exception {
        when(mail.createMimeMessage()).thenAnswer(invocation -> new JavaMailSenderImpl().createMimeMessage());
        String oldEmail = UUID.randomUUID() + "@example.test";
        var profile = RegisterRequest.builder().role("CLIENT").firstName("A").lastName("B").phone("123")
                .email(oldEmail).password("Ancien123!").build();
        var account = oldGoogle ? auth.createGoogleAccount(profile, oldEmail, UUID.randomUUID().toString()) : auth.register(profile);
        var user = users.findById(account.getId()).orElseThrow();
        GoogleAuthService.EmailProof proof;
        if (oldGoogle) {
            String nonce = google.passwordNonce(oldEmail);
            when(verifier.verify("old")).thenReturn(new GoogleIdentityVerifier.Identity(user.getGoogleSubject(), oldEmail, nonce));
            when(verifier.verify("bad")).thenReturn(new GoogleIdentityVerifier.Identity("other", oldEmail, nonce));
            assertThrows(IllegalArgumentException.class, () -> google.startGoogleEmailOwner(oldEmail, "bad"));
            assertThrows(IllegalArgumentException.class, () -> google.confirmEmailOwner(oldEmail, null, "old"));
            var ownerChallenge = google.startGoogleEmailOwner(oldEmail, "old");
            assertTrue(google.verifyCode(ownerChallenge.challengeId(), "00000x").isEmpty());
            String ownerTicket = google.verifyCode(ownerChallenge.challengeId(), sentCode(oldEmail)).orElseThrow();
            assertThrows(IllegalArgumentException.class, () -> google.startEmailChange(oldEmail, ownerTicket, "other@example.test", null));
            proof = google.verifyGoogleEmailOwner(oldEmail, ownerTicket);
            assertThrows(IllegalArgumentException.class, () -> google.verifyGoogleEmailOwner(oldEmail, ownerTicket));
        } else {
            assertThrows(IllegalArgumentException.class, () -> google.confirmEmailOwner(oldEmail, "incorrect", null));
            proof = google.confirmEmailOwner(oldEmail, "Ancien123!", null);
        }
        String target = UUID.randomUUID() + "@example.test";
        String newSubject = UUID.randomUUID().toString();
        if (newGoogle) when(verifier.verify("new")).thenReturn(new GoogleIdentityVerifier.Identity(newSubject, target, proof.nonce()));
        var challenge = google.startEmailChange(oldEmail, proof.proof(), target, newGoogle ? "new" : null);
        assertThrows(IllegalArgumentException.class, () -> google.startEmailChange(oldEmail, proof.proof(), target, newGoogle ? "new" : null));
        assertTrue(google.verifyCode(challenge.challengeId(), "00000x").isEmpty());
        String ticket = google.verifyCode(challenge.challengeId(), sentCode(target)).orElseThrow();
        if (oldGoogle && !newGoogle) {
            assertThrows(IllegalArgumentException.class, () -> google.completeEmailChange(oldEmail, ticket, null, null));
        }
        google.completeEmailChange(oldEmail, ticket, "Nouveau123!", "Nouveau123!");
        var updated = users.findById(account.getId()).orElseThrow();
        assertEquals(target, updated.getEmail());
        assertEquals(newGoogle ? newSubject : null, updated.getGoogleSubject());
        if (oldGoogle && newGoogle) assertFalse(updated.hasUsablePassword());
        assertFalse(jwt.isTokenValid(account.getToken(), oldEmail, updated.revision()));
        if (!oldGoogle && !newGoogle) {
            var replacement = RegisterRequest.builder().role("CLIENT").firstName("C").lastName("D").phone("123")
                    .email(oldEmail).password("Different123!").build();
            auth.register(replacement);
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/users/" + account.getId())
                    .header("Authorization", "Bearer " + account.getToken()))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
        }
        assertThrows(IllegalArgumentException.class, () -> google.completeEmailChange(target, ticket, "Nouveau123!", "Nouveau123!"));
        var login = new com.realestate.backend.dto.LoginRequest();
        login.setEmail(target);
        login.setPassword(oldGoogle && !newGoogle ? "Nouveau123!" : "Ancien123!");
        if (!oldGoogle || !newGoogle) assertNotNull(auth.login(login).getToken());
        var messages = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mail, atLeastOnce()).send(messages.capture());
        assertEquals(oldEmail, messages.getValue().getAllRecipients()[0].toString());
    }

    @Test void localAccountCanLinkGoogleWithItsExistingAddress() throws Exception {
        when(mail.createMimeMessage()).thenAnswer(invocation -> new JavaMailSenderImpl().createMimeMessage());
        String email = UUID.randomUUID() + "@example.test";
        var profile = RegisterRequest.builder().role("CLIENT").firstName("A").lastName("B").phone("123")
                .email(email).password("Ancien123!").build();
        var account = auth.register(profile);
        var proof = google.confirmEmailOwner(email, "Ancien123!", null);
        when(verifier.verify("new")).thenReturn(new GoogleIdentityVerifier.Identity("subject-" + UUID.randomUUID(), email, proof.nonce()));
        var challenge = google.startEmailChange(email, proof.proof(), null, "new");
        var ticket = google.verifyCode(challenge.challengeId(), sentCode(email)).orElseThrow();
        google.completeEmailChange(email, ticket, null, null);
        var updated = users.findById(account.getId()).orElseThrow();
        assertNotNull(updated.getGoogleSubject());
        var login = new com.realestate.backend.dto.LoginRequest();
        login.setEmail(email);
        login.setPassword("Ancien123!");
        assertNotNull(auth.login(login).getToken());
    }

    @Test void rejectsEmailAndGoogleIdentityAlreadyUsedByAnotherAccount() {
        String oldEmail = UUID.randomUUID() + "@example.test";
        String occupiedEmail = UUID.randomUUID() + "@example.test";
        var profile = RegisterRequest.builder().role("CLIENT").firstName("A").lastName("B").phone("123")
                .email(oldEmail).password("Ancien123!").build();
        auth.register(profile);
        var occupied = RegisterRequest.builder().role("CLIENT").firstName("C").lastName("D").phone("456")
                .email(occupiedEmail).password("Autre123!").build();
        auth.createGoogleAccount(occupied, occupiedEmail, "google-" + UUID.randomUUID());
        var occupiedUser = users.findByEmail(occupiedEmail).orElseThrow();
        var proof = google.confirmEmailOwner(oldEmail, "Ancien123!", null);
        assertThrows(IllegalArgumentException.class, () -> google.startEmailChange(oldEmail, proof.proof(), occupiedEmail.toUpperCase(), null));
        when(verifier.verify("taken")).thenReturn(new GoogleIdentityVerifier.Identity(occupiedUser.getGoogleSubject(), "new@example.test", proof.nonce()));
        assertThrows(IllegalArgumentException.class, () -> google.startEmailChange(oldEmail, proof.proof(), null, "taken"));
    }

    @Test void outdatedRegistrationPageCannotReportAnUnverifiedAccountAsCreated() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/register")
                        .contentType("application/json")
                        .content("{\"email\":\"ancienne-page@example.test\"}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message").isString());
        verifyNoInteractions(mail);
    }

    @Autowired GoogleAuthService google;
    @Autowired AuthService auth;
    @Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @Autowired com.realestate.backend.security.JwtService jwt;
    @Autowired UserRepository users;
    @Autowired AgencyProfileRepository agencies;
    @Autowired GoogleRegistrationRepository pending;
    @MockBean GoogleIdentityVerifier verifier;
    @MockBean JavaMailSender mail;

    private GoogleIdentityVerifier.Identity identity() {
        when(mail.createMimeMessage()).thenAnswer(invocation -> new JavaMailSenderImpl().createMimeMessage());
        String subject = UUID.randomUUID().toString();
        var identity = new GoogleIdentityVerifier.Identity(subject, subject + "@example.test");
        when(verifier.verify("credential")).thenReturn(identity);
        return identity;
    }

    private String sentCode(String email) throws Exception {
        var capture = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mail, atLeastOnce()).send(capture.capture());
        var message = capture.getValue();
        assertEquals(email, message.getAllRecipients()[0].toString());
        var output = new java.io.ByteArrayOutputStream();
        message.writeTo(output);
        var digits = Pattern.compile("\\b[0-9]{6}\\b").matcher(output.toString(java.nio.charset.StandardCharsets.UTF_8).split("Content-Type: text/plain")[1]);
        assertTrue(digits.find());
        return digits.group();
    }

    @ParameterizedTest @ValueSource(strings = {"CLIENT", "PROFESSIONAL"})
    void completesProfileAndLogsInOnlyWithOriginalGoogleIdentity(String role) throws Exception {
        var identity = identity();
        var challenge = google.start("credential");
        assertFalse(users.existsByEmail(identity.email()));
        assertThrows(IllegalArgumentException.class, () -> google.login("credential"));
        String code = sentCode(identity.email());
        String ticket = google.verifyCode(challenge.challengeId(), code).orElseThrow();
        assertTrue(google.verifyCode(challenge.challengeId(), code).isEmpty());
        var profile = RegisterRequest.builder().role("ADMIN").firstName("A").lastName("B").phone("123")
                .companyName("Agence").rcNumber("RC").iceNumber("ICE")
                .email("ignored@example.test").password("ignored").build();
        assertThrows(IllegalArgumentException.class, () -> google.finish(ticket, profile));
        profile.setRole(role);
        var account = google.finish(ticket, profile);
        assertEquals(identity.email(), account.getEmail());
        assertEquals(role, account.getRole());
        assertEquals(role.equals("PROFESSIONAL"), agencies.findByUserId(account.getId()).isPresent());
        assertThrows(IllegalArgumentException.class, () -> google.finish(ticket, profile));
        var loginChallenge = google.login("credential");
        var loginTicket = google.verifyCode(loginChallenge.challengeId(), sentCode(identity.email())).orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> google.savePassword(identity.email(), loginTicket, "Password123!", "Password123!"));
        assertNotNull(google.completeLogin(loginTicket).getToken());
        String nonce = google.passwordNonce(identity.email());
        when(verifier.verify("fresh")).thenReturn(new GoogleIdentityVerifier.Identity(identity.subject(), identity.email(), nonce));
        var change = google.startPassword(identity.email(), "fresh");
        var passwordTicket = google.verifyCode(change.challengeId(), sentCode(identity.email())).orElseThrow();
        google.savePassword(identity.email(), passwordTicket, "Password123!", "Password123!");
        var login = new com.realestate.backend.dto.LoginRequest();
        login.setEmail(identity.email());
        login.setPassword("Password123!");
        assertTrue(auth.login(login).isPasswordConfigured());
        assertFalse(jwt.isTokenValid(account.getToken(), identity.email(), 1));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/users/" + account.getId())
                .header("Authorization", "Bearer " + account.getToken()))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.code").value("SESSION_REVOKED"));
        var current = auth.login(login);
        var notification = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mail, atLeastOnce()).send(notification.capture());
        assertTrue(notification.getValue().getSubject().contains("mot de passe"));
        assertThrows(IllegalArgumentException.class, () -> google.startPassword(identity.email(), "fresh"));
        var secondNonce = google.passwordNonce(identity.email());
        when(verifier.verify("again")).thenReturn(new GoogleIdentityVerifier.Identity(identity.subject(), identity.email(), secondNonce));
        var second = google.startPassword(identity.email(), "again");
        var secondTicket = google.verifyCode(second.challengeId(), sentCode(identity.email())).orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> google.savePassword(identity.email(), secondTicket, "Nouveau123!", "different"));
        google.savePassword(identity.email(), secondTicket, "Nouveau123!", "Nouveau123!");
        assertThrows(RuntimeException.class, () -> auth.login(login));
        assertFalse(jwt.isTokenValid(current.getToken(), identity.email(), 2));
        var afterChange = google.login("credential");
        assertTrue(google.completeLogin(google.verifyCode(afterChange.challengeId(), sentCode(identity.email())).orElseThrow()).isGoogleAccount());
        when(verifier.verify("different")).thenReturn(new GoogleIdentityVerifier.Identity("different-sub", identity.email()));
        assertThrows(IllegalArgumentException.class, () -> google.login("different"));
        var user = users.findById(account.getId()).orElseThrow();
        user.setActive(false);
        users.save(user);
        assertThrows(IllegalArgumentException.class, () -> google.login("credential"));
    }

    @ParameterizedTest @ValueSource(strings = {"CLIENT", "PROFESSIONAL"})
    void localAccountRequiresVerifiedEmailAndCurrentPassword(String role) throws Exception {
        when(mail.createMimeMessage()).thenAnswer(invocation -> new JavaMailSenderImpl().createMimeMessage());
        String email = UUID.randomUUID() + "@example.test";
        var profile = RegisterRequest.builder().role(role).firstName("A").lastName("B").phone("123")
                .companyName("Agence").rcNumber("RC").iceNumber("ICE").email(email).password("Ancien123!").build();
        var start = google.startLocalRegistration(profile);
        assertFalse(users.existsByEmail(email));
        var ticket = google.verifyCode(start.challengeId(), sentCode(email)).orElseThrow();
        profile.setEmail("other@example.test");
        assertThrows(IllegalArgumentException.class, () -> google.finishLocalRegistration(ticket, profile));
        profile.setEmail(email);
        var account = google.finishLocalRegistration(ticket, profile);
        assertEquals(role, account.getRole());
        assertThrows(IllegalArgumentException.class, () -> google.finishLocalRegistration(ticket, profile));
        assertThrows(IllegalArgumentException.class, () -> google.startLocalPassword(email, "incorrect"));
        var change = google.startLocalPassword(email, "Ancien123!");
        var proof = google.verifyCode(change.challengeId(), sentCode(email)).orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> google.savePassword(email, proof, "Nouveau123!", "autre"));
        google.savePassword(email, proof, "Nouveau123!", "Nouveau123!");
        var user = users.findByEmail(email).orElseThrow();
        assertFalse(jwt.isTokenValid(account.getToken(), email, user.revision()));
        var login = new com.realestate.backend.dto.LoginRequest();
        login.setEmail(email);
        login.setPassword("Ancien123!");
        assertThrows(RuntimeException.class, () -> auth.login(login));
        login.setPassword("Nouveau123!");
        assertNotNull(auth.login(login).getToken());
        var notification = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mail, atLeastOnce()).send(notification.capture());
        assertTrue(notification.getValue().getSubject().contains("mot de passe"));
    }

    @Test void refusesToLinkAnExistingPasswordAccount() {
        var identity = identity();
        var profile = RegisterRequest.builder().email(identity.email()).password("Password123!").role("CLIENT")
                .firstName("A").lastName("B").phone("123").build();
        auth.register(profile);
        assertThrows(IllegalArgumentException.class, () -> google.start("credential"));
        assertThrows(IllegalArgumentException.class, () -> google.login("credential"));
        verify(mail, never()).send(any(MimeMessage.class));
    }

    @Test void enforcesAttemptLimitExpiryAndResend() throws Exception {
        var identity = identity();
        var challenge = google.start("credential");
        String code = sentCode(identity.email());
        assertThrows(IllegalArgumentException.class, () -> google.start("credential"));
        for (int i = 0; i < 5; i++) assertTrue(google.verifyCode(challenge.challengeId(), "wrong").isEmpty());
        assertTrue(google.verifyCode(challenge.challengeId(), code).isEmpty());

        GoogleRegistration row = pending.findAll().stream().filter(p -> p.getSubject().equals(identity.subject())).findFirst().orElseThrow();
        row.setSentAt(Instant.now().minusSeconds(61));
        pending.save(row);
        var replacement = google.start("credential");
        assertNotEquals(challenge.challengeId(), replacement.challengeId());
        String newCode = sentCode(identity.email());
        assertTrue(google.verifyCode(challenge.challengeId(), code).isEmpty());
        row = pending.findById(row.getId()).orElseThrow();
        row.setExpiresAt(Instant.now().minusSeconds(1));
        pending.save(row);
        assertTrue(google.verifyCode(replacement.challengeId(), newCode).isEmpty());
    }
}

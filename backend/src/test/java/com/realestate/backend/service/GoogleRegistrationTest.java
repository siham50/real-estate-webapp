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
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:google-auth;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false",
        "spring.mail.host=smtp.example.test", "urbanet.mail.from=urbanet@example.test"
})
class GoogleRegistrationTest {
    @Autowired GoogleAuthService google;
    @Autowired AuthService auth;
    @Autowired UserRepository users;
    @Autowired AgencyProfileRepository agencies;
    @Autowired GoogleRegistrationRepository pending;
    @MockBean GoogleIdentityVerifier verifier;
    @MockBean JavaMailSender mail;

    private GoogleIdentityVerifier.Identity identity() {
        String subject = UUID.randomUUID().toString();
        var identity = new GoogleIdentityVerifier.Identity(subject, subject + "@example.test");
        when(verifier.verify("credential")).thenReturn(identity);
        return identity;
    }

    private String sentCode(String email) {
        var capture = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, atLeastOnce()).send(capture.capture());
        var message = capture.getValue();
        assertArrayEquals(new String[]{email}, message.getTo());
        var digits = Pattern.compile("\\b[0-9]{6}\\b").matcher(message.getText());
        assertTrue(digits.find());
        return digits.group();
    }

    @ParameterizedTest @ValueSource(strings = {"CLIENT", "PROFESSIONAL"})
    void completesProfileAndLogsInOnlyWithOriginalGoogleIdentity(String role) {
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
        assertNotNull(google.login("credential").getToken());
        when(verifier.verify("different")).thenReturn(new GoogleIdentityVerifier.Identity("different-sub", identity.email()));
        assertThrows(IllegalArgumentException.class, () -> google.login("different"));
        var user = users.findById(account.getId()).orElseThrow();
        user.setActive(false);
        users.save(user);
        assertThrows(IllegalArgumentException.class, () -> google.login("credential"));
    }

    @Test void refusesToLinkAnExistingPasswordAccount() {
        var identity = identity();
        var profile = RegisterRequest.builder().email(identity.email()).password("password").role("CLIENT")
                .firstName("A").lastName("B").phone("123").build();
        auth.register(profile);
        assertThrows(IllegalArgumentException.class, () -> google.start("credential"));
        assertThrows(IllegalArgumentException.class, () -> google.login("credential"));
        verifyNoInteractions(mail);
    }

    @Test void enforcesAttemptLimitExpiryAndResend() {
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

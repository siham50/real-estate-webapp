package com.realestate.backend.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MessagePolicyTest {
    private final MessagePolicy policy = new MessagePolicy();
    @Test void rejectsExplicitSecretsAndValidCards() {
        assertTrue(policy.containsSensitiveContent("Mot de passe : secret123"));
        assertTrue(policy.containsSensitiveContent("Code de vérification : 481232"));
        assertTrue(policy.containsSensitiveContent("Carte : 4111 1111 1111 1111"));
    }
    @Test void allowsOrdinaryContactAndInvalidCards() {
        assertFalse(policy.containsSensitiveContent("Contactez-moi au 0612345678 ou par email a@example.com"));
        assertFalse(policy.containsSensitiveContent("Le prix est 1234567890123456 MAD"));
        assertFalse(policy.containsSensitiveContent("Ne partagez jamais votre mot de passe"));
    }
}

package com.realestate.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class PasswordPolicyTest {
    @ParameterizedTest
    @ValueSource(strings = {"Aa!123", "lowercase!", "UPPERCASE!", "NoSpecial123", "Abcdefgh "})
    void rejectsPasswordsMissingARequiredCondition(String password) {
        assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validate(password));
    }

    @Test void enforcesUtf8LimitAndConfirmation() {
        assertDoesNotThrow(() -> PasswordPolicy.validateConfirmed("Maison123!", "Maison123!"));
        assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validateConfirmed("Maison123!", "Autre123!"));
        assertThrows(IllegalArgumentException.class, () -> PasswordPolicy.validate("Aa!" + "é".repeat(35)));
    }
}

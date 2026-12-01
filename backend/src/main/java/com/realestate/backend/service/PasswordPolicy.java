package com.realestate.backend.service;

import java.nio.charset.StandardCharsets;

final class PasswordPolicy {
    private PasswordPolicy() {}

    static void validate(String password) {
        if (password == null || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72
                || password.codePoints().noneMatch(Character::isUpperCase)
                || password.codePoints().noneMatch(Character::isLowerCase)
                || password.codePoints().noneMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c))) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères, une majuscule, une minuscule et un caractère spécial (72 octets maximum).");
        }
    }

    static void validateConfirmed(String password, String confirmation) {
        validate(password);
        if (!password.equals(confirmation)) throw new IllegalArgumentException("Les mots de passe ne correspondent pas.");
    }
}
